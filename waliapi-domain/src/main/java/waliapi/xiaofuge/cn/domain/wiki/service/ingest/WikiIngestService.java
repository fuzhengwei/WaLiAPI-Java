package waliapi.xiaofuge.cn.domain.wiki.service.ingest;

import lombok.extern.slf4j.Slf4j;
import waliapi.xiaofuge.cn.domain.knowledge.adapter.port.IEmbedderPort;
import waliapi.xiaofuge.cn.domain.wiki.adapter.port.IWikiLlmPort;
import waliapi.xiaofuge.cn.domain.wiki.adapter.repository.IWikiRepository;
import waliapi.xiaofuge.cn.domain.wiki.model.entity.*;
import waliapi.xiaofuge.cn.domain.wiki.service.IWikiGraphService;
import waliapi.xiaofuge.cn.domain.wiki.service.IWikiIngestService;

import java.time.OffsetDateTime;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Wiki Ingest 服务实现
 * <p>
 * 流水线：读取源内容 → LLM 生成 wiki 页面 → 解析 frontmatter/wikilinks → 写入 DB → 更新图谱
 *
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
public class WikiIngestService implements IWikiIngestService {

    private final IWikiRepository wikiRepository;
    private final IWikiLlmPort llmService;
    private final IWikiGraphService graphService;
    private final IEmbedderPort embedder;
    private final String embeddingModelName;

    private static final Pattern FRONTMATTER_PATTERN = Pattern.compile(
            "^---\\s*\\n(.*?)\\n---\\s*\\n", Pattern.DOTALL);
    private static final Pattern WIKILINK_PATTERN = Pattern.compile(
            "\\[\\[([^\\]]+?)\\]\\]");
    private static final Pattern TITLE_PATTERN = Pattern.compile(
            "^title:\\s*(.+)$", Pattern.MULTILINE);
    private static final Pattern TAGS_PATTERN = Pattern.compile(
            "^tags:\\s*\\[?(.+?)\\]?$", Pattern.MULTILINE);
    /** Rust 端使用 ---PAGE--- 作为页面分隔符 */
    private static final String PAGE_SEPARATOR = "---PAGE---";

    public WikiIngestService(IWikiRepository wikiRepository, IWikiLlmPort llmService, IWikiGraphService graphService) {
        this(wikiRepository, llmService, graphService, null, "text-embedding-3-small");
    }

    public WikiIngestService(IWikiRepository wikiRepository, IWikiLlmPort llmService, IWikiGraphService graphService,
                             IEmbedderPort embedder, String embeddingModelName) {
        this.wikiRepository = wikiRepository;
        this.llmService = llmService;
        this.graphService = graphService;
        this.embedder = embedder;
        this.embeddingModelName = embeddingModelName;
    }

    @Override
    public String ingestSource(String projectId, String sourceId) {
        WikiSourceEntity source = wikiRepository.findSourceById(sourceId);
        if (source == null) {
            throw new RuntimeException("来源不存在: " + sourceId);
        }

        WikiProjectEntity project = wikiRepository.findProjectById(projectId);
        if (project == null) {
            throw new RuntimeException("项目不存在: " + projectId);
        }

        String taskId = wikiRepository.createTask(projectId, sourceId, "ingest");
        String now = OffsetDateTime.now().toString();

        try {
            wikiRepository.updateTaskStatus(taskId, "running", 0, 0, 3, null, null);

            // Step 1: 构建 LLM prompt
            String systemPrompt = buildSystemPrompt(project);
            String userPrompt = buildUserPrompt(source, project);

            wikiRepository.updateTaskStatus(taskId, "running", 10, 1, 3, null, null);

            // Step 2: 调用 LLM 生成 wiki 内容
            String llmResponse = llmService.chat(
                    project.getIngestModel() != null ? project.getIngestModel() : "gpt-4.1",
                    project.getIngestChannelId(),
                    systemPrompt,
                    userPrompt);

            wikiRepository.updateTaskStatus(taskId, "running", 50, 2, 3, null, null);

            // Step 3: 解析 LLM 输出，提取页面
            List<ParsedPage> pages = parseLlmResponse(llmResponse, source);

            // Step 4: 写入每个页面
            for (ParsedPage page : pages) {
                String contentHash = Integer.toHexString(page.content.hashCode());
                wikiRepository.upsertPage(
                        projectId, page.path, page.title, page.pageType,
                        page.content, contentHash, (long) estimateTokens(page.content),
                        page.wikilinks, page.frontmatter, page.tags);
            }

            // Step 5: 更新 source 状态
            wikiRepository.updateSourceStatus(sourceId, "ready", pages.size(), null);

            // Step 6: 更新项目统计
            int totalPages = wikiRepository.countPagesByProjectId(projectId);
            int readySources = wikiRepository.countSourcesByProjectIdAndStatus(projectId, "ready");
            wikiRepository.updateProjectCounts(projectId, totalPages, readySources, now);

            // Step 7: 重建图谱
            // 使用图谱服务完整重建所有边类型（wikilink + tag_share + same_type + reference）
            graphService.rebuildGraph(projectId);

            // Step 8: 预计算页面 embedding（异步，不阻塞摄入流程）
            try {
                precomputeEmbeddings(projectId, pages);
            } catch (Exception e) {
                log.warn("Wiki 页面 embedding 预计算失败（不影响摄入结果）: projectId={}, error={}", projectId, e.getMessage());
            }

            String resultJson = String.format("{\"pages\":%d}", pages.size());
            wikiRepository.updateTaskStatus(taskId, "completed", 100, 3, 3, resultJson, null);

            log.info("Wiki ingest 完成: projectId={}, sourceId={}, pages={}", projectId, sourceId, pages.size());
            return taskId;

        } catch (Exception e) {
            log.error("Wiki ingest 失败: projectId={}, sourceId={}", projectId, sourceId, e);
            String errorMsg = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            wikiRepository.updateTaskStatus(taskId, "failed", 0, 0, 3, null, errorMsg);
            wikiRepository.updateSourceStatus(sourceId, "error", 0, errorMsg);
            return taskId;
        }
    }

    @Override
    public WikiIngestTaskEntity getTask(String projectId, String taskId) {
        List<WikiIngestTaskEntity> tasks = wikiRepository.findTasksByProjectId(projectId);
        return tasks.stream()
                .filter(t -> taskId.equals(t.getId()))
                .findFirst()
                .orElse(null);
    }

    @Override
    public List<WikiIngestTaskEntity> listTasks(String projectId) {
        return wikiRepository.findTasksByProjectId(projectId);
    }

    @Override
    public List<String> rescanSources(String projectId) {
        List<WikiSourceEntity> sources = wikiRepository.findSourcesByProjectId(projectId);
        List<String> taskIds = new ArrayList<>();
        for (WikiSourceEntity source : sources) {
            String taskId = ingestSource(projectId, source.getId());
            taskIds.add(taskId);
        }
        log.info("Wiki rescan 完成: projectId={}, sources={}, tasks={}", projectId, sources.size(), taskIds.size());
        return taskIds;
    }

    @Override
    public Map<String, Object> getQueueStatus(String projectId) {
        List<WikiIngestTaskEntity> tasks = wikiRepository.findTasksByProjectId(projectId);
        int pending = 0, running = 0, completed = 0, failed = 0;
        for (WikiIngestTaskEntity task : tasks) {
            String status = task.getStatus();
            if (status == null) continue;
            switch (status) {
                case "pending" -> pending++;
                case "running" -> running++;
                case "completed" -> completed++;
                case "failed" -> failed++;
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("pending", pending);
        result.put("running", running);
        result.put("completed", completed);
        result.put("failed", failed);
        result.put("total", tasks.size());
        return result;
    }

    // ==================== 内部方法 ====================

    private String buildSystemPrompt(WikiProjectEntity project) {
        StringBuilder sb = new StringBuilder();
        sb.append("你是一个 Wiki 知识库内容生成器。请将给定的源内容转换为结构清晰的 Markdown Wiki 页面。\n\n");
        sb.append("## 页面格式要求\n");
        sb.append("每个页面必须以 YAML frontmatter 开头：\n");
        sb.append("```\n---\ntitle: 页面标题\npath: folder/page-name\ntags: [标签1, 标签2]\n---\n```\n\n");
        sb.append("## 内容要求\n");
        sb.append("- 使用 [[页面名称]] 语法创建内部链接\n");
        sb.append("- 如果源内容涵盖不同主题，请拆分为多个页面\n");
        sb.append("- 页面标题和路径使用英文或拼音，路径小写，单词用连字符连接\n");
        sb.append("- 内容使用中文撰写，保持专业性和可读性\n");
        sb.append("- 代码块使用正确的语言标注\n\n");
        sb.append("## 页面分隔符\n");
        sb.append("多个页面之间用独占一行的分隔符分隔：---PAGE---\n");
        if (project.getSchemaText() != null && !project.getSchemaText().isBlank()) {
            sb.append("\n## 项目 Schema\n").append(project.getSchemaText()).append("\n");
        }
        return sb.toString();
    }

    private String buildUserPrompt(WikiSourceEntity source, WikiProjectEntity project) {
        StringBuilder sb = new StringBuilder();
        sb.append("源文件名：").append(source.getFilename()).append("\n");
        sb.append("来源类型：").append(source.getSourceType()).append("\n\n");
        sb.append("请根据以下源内容生成 Wiki 页面：\n\n");
        if (source.getContent() != null && !source.getContent().isBlank()) {
            sb.append("=== 源内容开始 ===\n");
            sb.append(source.getContent());
            sb.append("\n=== 源内容结束 ===\n");
        }
        return sb.toString();
    }

    /**
     * 解析 LLM 响应，提取多个 wiki 页面
     */
    private List<ParsedPage> parseLlmResponse(String response, WikiSourceEntity source) {
        List<ParsedPage> pages = new ArrayList<>();

        // 按 ---PAGE--- 分割（与 Rust 端一致）
        String[] parts = response.split(Pattern.quote(PAGE_SEPARATOR));

        for (String part : parts) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) continue;

            ParsedPage page = new ParsedPage();

            // 提取 frontmatter
            Matcher fmMatcher = FRONTMATTER_PATTERN.matcher(trimmed);
            if (fmMatcher.find()) {
                page.frontmatter = fmMatcher.group(1).trim();
                page.content = trimmed.substring(fmMatcher.end()).trim();

                // 从 frontmatter 提取 title
                Matcher titleMatcher = TITLE_PATTERN.matcher(page.frontmatter);
                if (titleMatcher.find()) {
                    page.title = titleMatcher.group(1).trim();
                }

                // 从 frontmatter 提取 tags
                Matcher tagsMatcher = TAGS_PATTERN.matcher(page.frontmatter);
                if (tagsMatcher.find()) {
                    page.tags = tagsMatcher.group(1).trim();
                }

                // 从 frontmatter 提取 path
                Matcher pathMatcher = Pattern.compile("^path:\\s*(.+)$", Pattern.MULTILINE).matcher(page.frontmatter);
                if (pathMatcher.find()) {
                    page.path = pathMatcher.group(1).trim();
                }
            } else {
                page.content = trimmed;
            }

            // 如果没有 title，从第一个标题行提取
            if (page.title == null || page.title.isEmpty()) {
                Matcher h1Matcher = Pattern.compile("^#\\s+(.+)$", Pattern.MULTILINE).matcher(trimmed);
                if (h1Matcher.find()) {
                    page.title = h1Matcher.group(1).trim();
                } else {
                    page.title = source.getFilename();
                }
            }

            // 如果没有 path，从 title 生成
            if (page.path == null || page.path.isEmpty()) {
                page.path = sanitizePath(page.title);
            }

            // 提取 wikilinks
            List<String> links = new ArrayList<>();
            Matcher linkMatcher = WIKILINK_PATTERN.matcher(page.content);
            while (linkMatcher.find()) {
                links.add(linkMatcher.group(1).trim());
            }
            page.wikilinks = links.isEmpty() ? null : String.join(",", links);

            // 推断 pageType
            page.pageType = inferPageType(page.path, page.content);

            pages.add(page);
        }

        if (pages.isEmpty()) {
            // 至少创建一个页面
            ParsedPage page = new ParsedPage();
            page.title = source.getFilename();
            page.path = sanitizePath(source.getFilename());
            page.content = response;
            page.pageType = "note";
            pages.add(page);
        }

        return pages;
    }

    // rebuildGraphEdges 已移除，改用 graphService.rebuildGraph 完整重建所有边类型


    private String sanitizePath(String title) {
        if (title == null) return "untitled";
        return title.toLowerCase()
                .replaceAll("[^a-z0-9\\u4e00-\\u9fff]+", "-")
                .replaceAll("^-+|-+$", "")
                + ".md";
    }

    private String inferPageType(String path, String content) {
        if (path == null) return "note";
        String lower = path.toLowerCase();
        if (lower.contains("index") || lower.contains("home") || lower.contains("readme")) return "index";
        if (lower.contains("api") || lower.contains("reference")) return "reference";
        if (lower.contains("guide") || lower.contains("tutorial")) return "guide";
        if (content != null && content.contains("```")) return "reference";
        return "note";
    }

    private int estimateTokens(String text) {
        if (text == null || text.isEmpty()) return 0;
        return (int) (text.length() / 4.0);
    }

    /**
     * 预计算页面 embedding 并持久化到数据库
     * 这样后续向量搜索无需每次实时调用 embedding API
     */
    private void precomputeEmbeddings(String projectId, List<ParsedPage> pages) {
        if (embedder == null) {
            log.debug("Embedder 未配置，跳过 embedding 预计算");
            return;
        }

        int success = 0, failed = 0;
        for (ParsedPage page : pages) {
            try {
                // 查找数据库中的页面记录（获取 id）
                WikiPageEntity pageEntity = wikiRepository.findPageByProjectIdAndPath(projectId, page.path);
                if (pageEntity == null) {
                    log.warn("预计算 embedding 时未找到页面: path={}", page.path);
                    continue;
                }

                // 跳过已计算且未变更的页面
                if ("done".equals(pageEntity.getEmbeddingStatus())
                        && pageEntity.getEmbeddingModel() != null
                        && pageEntity.getEmbeddingModel().equals(embeddingModelName)) {
                    continue;
                }

                // 标记为 pending
                wikiRepository.updateEmbeddingStatus(pageEntity.getId(), "pending", embeddingModelName);

                // 截断内容用于 embedding
                String contentForEmbedding = page.content;
                if (contentForEmbedding != null && contentForEmbedding.length() > 2000) {
                    contentForEmbedding = contentForEmbedding.substring(0, 2000);
                }

                // 生成 embedding
                float[] vec = embedder.embed(contentForEmbedding, embeddingModelName);

                // 序列化为 byte[]（小端序，与 IndexService 一致）
                byte[] embeddingBytes = serializeVector(vec);

                // 持久化
                wikiRepository.updateEmbedding(pageEntity.getId(), embeddingBytes, "done", embeddingModelName);
                success++;
            } catch (Exception e) {
                log.warn("页面 embedding 预计算失败: path={}, error={}", page.path, e.getMessage());
                failed++;
            }
        }

        if (success + failed > 0) {
            log.info("Wiki embedding 预计算完成: projectId={}, success={}, failed={}", projectId, success, failed);
        }
    }

    /**
     * 将 float[] 序列化为 byte[]（小端序）
     * 与 IndexService.serializeVector 保持一致
     */
    private byte[] serializeVector(float[] vec) {
        if (vec == null || vec.length == 0) return new byte[0];
        java.nio.ByteBuffer bb = java.nio.ByteBuffer.allocate(vec.length * 4).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        for (float v : vec) {
            bb.putFloat(v);
        }
        return bb.array();
    }

    /**
     * 解析后的页面数据
     */
    private static class ParsedPage {
        String path;
        String title;
        String pageType;
        String content;
        String frontmatter;
        String wikilinks;
        String tags;
    }
}
