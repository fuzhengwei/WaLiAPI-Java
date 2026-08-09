package waliapi.xiaofuge.cn.domain.wiki.service.rag;

import lombok.extern.slf4j.Slf4j;
import waliapi.xiaofuge.cn.domain.wiki.adapter.port.IWikiLlmService;
import waliapi.xiaofuge.cn.domain.wiki.adapter.port.IWikiRepository;
import waliapi.xiaofuge.cn.domain.wiki.model.entity.*;
import waliapi.xiaofuge.cn.domain.wiki.service.IWikiRagService;
import waliapi.xiaofuge.cn.domain.wiki.service.IWikiSearchService;
import waliapi.xiaofuge.cn.domain.wiki.service.search.WikiSearchService;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Wiki RAG 问答服务实现 V2
 * <p>
 * 改进点：
 * 1. chunk 级 context 构建（而非整页截断）
 * 2. 图谱 1-hop 邻居扩展上下文
 * 3. 中文 system prompt
 * 4. 支持搜索模式选择
 * 5. 高亮 snippet 提取
 *
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
public class WikiRagService implements IWikiRagService {

    private final IWikiRepository wikiRepository;
    private final IWikiSearchService searchService;
    private final IWikiLlmService llmService;

    /** chunk 大小（字符数） */
    private static final int CHUNK_SIZE = 1200;
    /** chunk 重叠 */
    private static final int CHUNK_OVERLAP = 200;
    /** 单个 chunk 最大 context 字符数 */
    private static final int MAX_CHUNK_CONTEXT = 800;
    /** 最大 context 总长度 */
    private static final int MAX_CONTEXT_LENGTH = 8000;
    /** 图谱扩展最大页面数 */
    private static final int MAX_GRAPH_EXPANSION = 2;

    /** 可配置的图谱扩展上限，默认 MAX_GRAPH_EXPANSION */
    private int graphExpansionLimit = MAX_GRAPH_EXPANSION;

    public WikiRagService(IWikiRepository wikiRepository,
                          IWikiSearchService searchService,
                          IWikiLlmService llmService) {
        this.wikiRepository = wikiRepository;
        this.searchService = searchService;
        this.llmService = llmService;
    }

    @Override
    public WikiRagAnswerEntity ask(String projectId, String question, int topK,
                                   String model, List<Map<String, String>> history) {
        return ask(projectId, question, topK, model, history, "hybrid");
    }

    public WikiRagAnswerEntity ask(String projectId, String question, int topK,
                                   String model, List<Map<String, String>> history,
                                   String searchMode) {
        return ask(projectId, question, topK, model, history, searchMode, MAX_GRAPH_EXPANSION);
    }

    /**
     * 增强问答：支持搜索模式选择与图谱扩展深度
     *
     * @param searchMode keyword | vector | hybrid
     * @param graphExpansion 图谱扩展页面数上限（1-5）
     */
    public WikiRagAnswerEntity ask(String projectId, String question, int topK,
                                   String model, List<Map<String, String>> history,
                                   String searchMode, int graphExpansion) {
        int effectiveExpansion = Math.max(1, Math.min(5, graphExpansion));
        WikiProjectEntity project = wikiRepository.findProjectById(projectId);
        if (project == null) {
            return WikiRagAnswerEntity.builder()
                    .answer("项目不存在")
                    .sources(List.of())
                    .usage(Map.of())
                    .build();
        }

        // 1. 检索相关页面（使用指定搜索模式）
        List<WikiSearchResultEntity> results;
        if (searchService instanceof WikiSearchService wss) {
            results = wss.search(projectId, question, topK, searchMode);
        } else {
            results = searchService.search(projectId, question, topK);
        }

        if (results.isEmpty()) {
            return WikiRagAnswerEntity.builder()
                    .answer("未找到相关 wiki 页面来回答这个问题。请尝试换个关键词，或先摄入相关文档。")
                    .sources(List.of())
                    .usage(Map.of())
                    .build();
        }

        // 2. 获取页面完整内容
        List<WikiPageEntity> pages = wikiRepository.findPagesByProjectId(projectId);
        Map<String, WikiPageEntity> pageByPath = pages.stream()
                .collect(Collectors.toMap(WikiPageEntity::getPath, p -> p, (a, b) -> a));

        // 3. 图谱扩展：沿图谱边找到相关邻居页面
        Set<String> expandedPaths = expandContextViaGraph(projectId, results, pageByPath, effectiveExpansion);

        // 4. 构建 chunk 级 context
        StringBuilder context = new StringBuilder();
        List<WikiRagAnswerEntity.WikiAnswerSource> sources = new ArrayList<>();
        Set<String> addedPaths = new HashSet<>();

        // 先添加直接检索到的页面
        for (WikiSearchResultEntity r : results) {
            if (addedPaths.contains(r.getPath())) continue;
            addedPaths.add(r.getPath());

            WikiPageEntity page = pageByPath.get(r.getPath());
            String content = page != null ? page.getContent() : r.getSnippet();

            String chunk = extractBestChunk(content, question, MAX_CHUNK_CONTEXT);
            context.append("=== 页面: ").append(r.getTitle()).append(" ===\n");
            context.append("路径: ").append(r.getPath()).append("\n");
            context.append(chunk).append("\n\n");

            sources.add(WikiRagAnswerEntity.WikiAnswerSource.builder()
                    .path(r.getPath())
                    .title(r.getTitle())
                    .score(r.getScore())
                    .snippet(r.getSnippet())
                    .build());

            if (context.length() >= MAX_CONTEXT_LENGTH) break;
        }

        // 添加图谱扩展的页面（标记为关联来源）
        for (String path : expandedPaths) {
            if (addedPaths.contains(path)) continue;
            if (context.length() >= MAX_CONTEXT_LENGTH) break;

            WikiPageEntity page = pageByPath.get(path);
            if (page == null) continue;

            addedPaths.add(path);
            String chunk = extractBestChunk(page.getContent(), question, MAX_CHUNK_CONTEXT);

            context.append("=== 关联页面: ").append(page.getTitle()).append(" ===\n");
            context.append("路径: ").append(path).append(" (图谱关联)\n");
            context.append(chunk).append("\n\n");

            sources.add(WikiRagAnswerEntity.WikiAnswerSource.builder()
                    .path(path)
                    .title(page.getTitle())
                    .score(0.0)
                    .snippet(extractSnippet(page.getContent(), question, 200))
                    .build());
        }

        // 5. 构建中文 prompt
        String systemPrompt = buildSystemPrompt(project);
        String userPrompt = buildUserPrompt(question, history);

        // 6. 调用 LLM
        String chatModel = model != null ? model : (project.getChatModel() != null ? project.getChatModel() : "gpt-4.1");
        String channelId = project.getChatChannelId();

        Map<String, Object> llmResult = llmService.chatWithUsage(chatModel, channelId, systemPrompt + context, userPrompt);

        String answer = (String) llmResult.getOrDefault("answer", "");
        @SuppressWarnings("unchecked")
        Map<String, Object> usage = (Map<String, Object>) llmResult.getOrDefault("usage", Map.of());

        // 7. 保存对话记录
        String sourcesStr = sources.stream()
                .map(WikiRagAnswerEntity.WikiAnswerSource::getPath)
                .collect(Collectors.joining(","));
        wikiRepository.saveSession(projectId, "user", question, null, chatModel);
        wikiRepository.saveSession(projectId, "assistant", answer, sourcesStr, chatModel);

        return WikiRagAnswerEntity.builder()
                .answer(answer)
                .sources(sources)
                .usage(usage)
                .build();
    }

    // ==================== Graph Expansion ====================

    /**
     * 通过图谱扩展上下文：找到检索结果的 1-hop 邻居页面
     */
    private Set<String> expandContextViaGraph(String projectId,
                                               List<WikiSearchResultEntity> results,
                                               Map<String, WikiPageEntity> pageByPath,
                                               int maxExpansion) {
        Set<String> expanded = new LinkedHashSet<>();
        Set<String> directPaths = results.stream()
                .map(WikiSearchResultEntity::getPath)
                .collect(Collectors.toSet());

        for (WikiSearchResultEntity r : results) {
            if (expanded.size() >= maxExpansion) break;

            try {
                List<WikiGraphEdgeEntity> neighborEdges = wikiRepository.findNeighborEdges(projectId, r.getPath());
                for (WikiGraphEdgeEntity edge : neighborEdges) {
                    String neighborPath = edge.getSourcePage().equals(r.getPath())
                            ? edge.getTargetPage()
                            : edge.getSourcePage();

                    // 排除已在直接检索结果中的页面
                    if (!directPaths.contains(neighborPath) && pageByPath.containsKey(neighborPath)) {
                        expanded.add(neighborPath);
                        if (expanded.size() >= maxExpansion) break;
                    }
                }
            } catch (Exception e) {
                log.debug("图谱扩展失败 for path {}: {}", r.getPath(), e.getMessage());
            }
        }

        return expanded;
    }

    // ==================== Chunk Extraction ====================

    /**
     * 从页面内容中提取与问题最相关的 chunk
     */
    private String extractBestChunk(String content, String question, int maxLen) {
        if (content == null || content.isEmpty()) return "";
        if (content.length() <= maxLen) return content;

        // 将内容分块
        List<String> chunks = splitIntoChunks(content, CHUNK_SIZE, CHUNK_OVERLAP);

        // 找到与问题最相关的 chunk（基于关键词重叠）
        String lowerQuestion = question.toLowerCase();
        String bestChunk = chunks.get(0);
        int bestScore = -1;

        for (String chunk : chunks) {
            int score = computeRelevanceScore(chunk.toLowerCase(), lowerQuestion);
            if (score > bestScore) {
                bestScore = score;
                bestChunk = chunk;
            }
        }

        // 截断到 maxLen
        if (bestChunk.length() > maxLen) {
            bestChunk = bestChunk.substring(0, maxLen) + "...";
        }

        return bestChunk;
    }

    private List<String> splitIntoChunks(String text, int chunkSize, int overlap) {
        List<String> chunks = new ArrayList<>();
        if (text == null || text.isEmpty()) return chunks;

        int start = 0;
        while (start < text.length()) {
            int end = Math.min(start + chunkSize, text.length());
            chunks.add(text.substring(start, end));
            if (end >= text.length()) break;
            start = end - overlap;
        }
        return chunks;
    }

    private int computeRelevanceScore(String chunkLower, String questionLower) {
        int score = 0;
        // 按空格分词
        String[] words = questionLower.split("\\s+");
        for (String word : words) {
            if (word.length() < 2) continue;
            int idx = 0;
            while ((idx = chunkLower.indexOf(word, idx)) != -1) {
                score += word.length() >= 4 ? 3 : 1; // 长词权重更高
                idx += word.length();
            }
        }
        // 中文二元组匹配（提升中文相关性判断）
        for (int i = 0; i < questionLower.length() - 1; i++) {
            char c1 = questionLower.charAt(i);
            char c2 = questionLower.charAt(i + 1);
            if (isChinese(c1) && isChinese(c2)) {
                String bigram = questionLower.substring(i, i + 2);
                int idx = 0;
                while ((idx = chunkLower.indexOf(bigram, idx)) != -1) {
                    score += 2;
                    idx += 2;
                }
            }
        }
        return score;
    }

    private boolean isChinese(char c) {
        return c >= 0x4E00 && c <= 0x9FFF;
    }

    // ==================== Prompt Building ====================

    private String buildSystemPrompt(WikiProjectEntity project) {
        StringBuilder sb = new StringBuilder();
        sb.append("你是一个专业的 Wiki 知识库助手。请根据下方提供的 Wiki 页面内容来回答用户的问题。\n\n");
        sb.append("## 回答要求\n");
        sb.append("1. **基于事实**：严格基于提供的页面内容回答，不要编造或臆测信息\n");
        sb.append("2. **标注来源**：引用信息时标注页面路径，格式为「参考：folder/page-name」\n");
        sb.append("3. **诚实告知**：如果页面内容不足以完整回答问题，明确指出缺失的部分\n");
        sb.append("4. **结构清晰**：回答使用中文，保持结构清晰，适当使用标题、列表、代码块\n");
        sb.append("5. **代码示例**：如果涉及代码，给出具体可运行的代码示例并解释\n");
        sb.append("6. **关联拓展**：如果上下文中有「图谱关联」标记的页面，可酌情参考其内容拓展回答\n\n");

        if (project.getName() != null) {
            sb.append("## 当前项目\n");
            sb.append("项目名称：").append(project.getName()).append("\n");
        }
        if (project.getDescription() != null) {
            sb.append("项目描述：").append(project.getDescription()).append("\n");
        }

        sb.append("\n## 参考页面内容\n");
        sb.append("以下是从 Wiki 知识库中检索到的相关页面内容，请基于这些内容回答问题：\n\n");

        return sb.toString();
    }

    private String buildUserPrompt(String question, List<Map<String, String>> history) {
        StringBuilder sb = new StringBuilder();

        // 添加历史对话（最多取最近 6 轮）
        if (history != null && !history.isEmpty()) {
            int start = Math.max(0, history.size() - 12); // 最多 12 条消息 = 6 轮
            List<Map<String, String>> recentHistory = history.subList(start, history.size());

            if (!recentHistory.isEmpty()) {
                sb.append("## 对话历史\n");
                for (Map<String, String> msg : recentHistory) {
                    String role = msg.get("role");
                    String content = msg.get("content");
                    if (role != null && content != null) {
                        String roleLabel = "user".equals(role) ? "用户" : "助手";
                        sb.append(roleLabel).append(": ").append(content).append("\n");
                    }
                }
                sb.append("\n");
            }
        }

        sb.append("## 当前问题\n").append(question);
        return sb.toString();
    }

    // ==================== Utils ====================

    private String extractSnippet(String content, String query, int maxLen) {
        if (content == null || content.isEmpty()) return "";
        int idx = content.toLowerCase().indexOf(query.toLowerCase());
        if (idx < 0) {
            return content.length() > maxLen ? content.substring(0, maxLen) + "..." : content;
        }
        int start = Math.max(0, idx - maxLen / 3);
        int end = Math.min(content.length(), start + maxLen);
        String snippet = content.substring(start, end);
        if (start > 0) snippet = "..." + snippet;
        if (end < content.length()) snippet = snippet + "...";
        return snippet;
    }
}
