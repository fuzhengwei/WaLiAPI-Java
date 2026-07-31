package waliapi.xiaofuge.cn.domain.knowledge.service;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import waliapi.xiaofuge.cn.domain.gateway.model.entity.ProxyRequestEntity;
import waliapi.xiaofuge.cn.domain.gateway.model.entity.ProxyResponseEntity;
import waliapi.xiaofuge.cn.domain.gateway.service.ProxyService;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.RagAnswerEntity;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.RetrievalDetailEntity;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.SearchResultEntity;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.SourceInfoEntity;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.UsageInfoEntity;

import java.util.*;

/**
 * RAG 问答服务
 * 对应 Rust 版 rag 模块
 * <p>
 * 提供标准 RAG 问答、可配置搜索参数的 RAG 问答、
 * 以及多轮深度研究功能。
 */
@Slf4j
@Component
public class RagService {

    private final RetrieverService retrieverService;
    private final EmbedderService embedderService;
    private final ProxyService proxyService;

    public RagService(RetrieverService retrieverService, EmbedderService embedderService, ProxyService proxyService) {
        this.retrieverService = retrieverService;
        this.embedderService = embedderService;
        this.proxyService = proxyService;
    }

    /**
     * 标准 RAG 问答
     *
     * @param kbId          知识库ID
     * @param query         用户问题
     * @param embeddingModel 嵌入模型
     * @param chatModel     对话模型
     * @param topK          检索结果数
     * @param history       对话历史
     * @return RAG 回答
     */
    public RagAnswerEntity ask(String kbId, String query, String embeddingModel,
                                String chatModel, int topK, List<ConversationMessage> history) {
        log.info("RAG问答: kbId={}, query={}, chatModel={}, topK={}", kbId, query, chatModel, topK);

        // 1. 生成查询向量
        float[] queryEmbedding = embedderService.embed(query, embeddingModel);

        // 2. 混合搜索
        List<SearchResultEntity> results = retrieverService.hybridSearch(
                kbId, query, queryEmbedding, topK, 0.7f, 0.3f);

        // 3. 构建上下文
        String context = buildContext(results);

        // 4. 构建 RAG 提示词
        String prompt = buildRagPrompt(context, query, history);

        // 5. 裁剪上下文以适应 token 限制
        int contextLimit = getModelContextLimit(chatModel);
        prompt = trimContext(prompt, contextLimit);

        // 6. 调用 LLM
        ProxyRequestEntity request = ProxyRequestEntity.builder()
                .model(chatModel)
                .body(buildChatRequestBody(prompt, chatModel, history))
                .stream(false)
                .build();

        ProxyResponseEntity response = proxyService.forward(request);

        // 7. 构建回答
        return buildAnswer(response, results);
    }

    /**
     * 可配置搜索参数的 RAG 问答
     *
     * @param kbId           知识库ID
     * @param query          用户问题
     * @param embeddingModel 嵌入模型
     * @param chatModel      对话模型
     * @param topK           检索结果数
     * @param searchMode     搜索模式: hybrid/vector/keyword
     * @param vectorWeight   向量搜索权重
     * @param keywordWeight  关键词搜索权重
     * @param history        对话历史
     * @return RAG 回答
     */
    public RagAnswerEntity askWithConfig(String kbId, String query, String embeddingModel,
                                          String chatModel, int topK, String searchMode,
                                          float vectorWeight, float keywordWeight,
                                          List<ConversationMessage> history) {
        log.info("可配置RAG问答: kbId={}, mode={}, vectorWeight={}, keywordWeight={}", kbId, searchMode, vectorWeight, keywordWeight);

        // keyword 模式不需要 embedding，跳过以节省 API 调用
        boolean needEmbedding = !"keyword".equalsIgnoreCase(searchMode);
        float[] queryEmbedding = needEmbedding ? embedderService.embed(query, embeddingModel) : null;

        List<SearchResultEntity> results;
        switch (searchMode.toLowerCase()) {
            case "vector":
                results = retrieverService.search(kbId, queryEmbedding, topK);
                break;
            case "keyword":
                results = retrieverService.keywordSearch(kbId, query, topK);
                break;
            case "hybrid":
            default:
                results = retrieverService.hybridSearch(kbId, query, queryEmbedding, topK, vectorWeight, keywordWeight);
                break;
        }

        String context = buildContext(results);
        String prompt = buildRagPrompt(context, query, history);

        int contextLimit = getModelContextLimit(chatModel);
        prompt = trimContext(prompt, contextLimit);

        ProxyRequestEntity request = ProxyRequestEntity.builder()
                .model(chatModel)
                .body(buildChatRequestBody(prompt, chatModel, history))
                .stream(false)
                .build();

        ProxyResponseEntity response = proxyService.forward(request);
        return buildAnswer(response, results);
    }

    /**
     * 多轮深度研究
     * 通过多次检索和生成，逐步深入理解问题
     *
     * @param kbId           知识库ID
     * @param query          用户问题
     * @param embeddingModel 嵌入模型
     * @param chatModel      对话模型
     * @param topK           每轮检索结果数
     * @param maxRounds      最大研究轮数
     * @return RAG 回答
     */
    public RagAnswerEntity deepResearch(String kbId, String query, String embeddingModel,
                                         String chatModel, int topK, int maxRounds) {
        log.info("深度研究: kbId={}, query={}, maxRounds={}", kbId, query, maxRounds);

        List<SearchResultEntity> allResults = new ArrayList<>();
        List<ConversationMessage> history = new ArrayList<>();
        history.add(new ConversationMessage("user", query));

        String currentQuery = query;
        StringBuilder accumulatedAnswer = new StringBuilder();

        for (int round = 0; round < maxRounds; round++) {
            log.info("深度研究 第{}轮, query={}", round + 1, currentQuery);

            // 检索
            float[] queryEmbedding = embedderService.embed(currentQuery, embeddingModel);
            List<SearchResultEntity> roundResults = retrieverService.hybridSearch(
                    kbId, currentQuery, queryEmbedding, topK, 0.7f, 0.3f);

            // 去重合并
            Set<String> existingIds = new HashSet<>();
            for (SearchResultEntity r : allResults) {
                existingIds.add(r.getChunkId());
            }
            for (SearchResultEntity r : roundResults) {
                if (!existingIds.contains(r.getChunkId())) {
                    allResults.add(r);
                    existingIds.add(r.getChunkId());
                }
            }

            // 构建上下文并生成
            String context = buildContext(allResults);
            String prompt = buildRagPrompt(context, query, history);

            int contextLimit = getModelContextLimit(chatModel);
            prompt = trimContext(prompt, contextLimit);

            ProxyRequestEntity request = ProxyRequestEntity.builder()
                    .model(chatModel)
                    .body(buildChatRequestBody(prompt, chatModel, history))
                    .stream(false)
                    .build();

            ProxyResponseEntity response = proxyService.forward(request);

            if (response.isSuccess() && response.getBody() != null) {
                String answer = extractAnswer(response.getBody());
                accumulatedAnswer.append(answer);

                // 如果不是最后一轮，生成后续问题
                if (round < maxRounds - 1) {
                    history.add(new ConversationMessage("assistant", answer));
                    currentQuery = generateFollowUpQuery(query, answer, chatModel);
                    history.add(new ConversationMessage("user", currentQuery));

                    if (currentQuery == null || currentQuery.isBlank()) {
                        log.info("后续问题为空, 提前结束");
                        break;
                    }
                }
            } else {
                log.warn("深度研究第{}轮失败: {}", round + 1, response.getErrorMessage());
                break;
            }
        }

        return RagAnswerEntity.builder()
                .answer(accumulatedAnswer.toString())
                .sources(buildSources(allResults))
                .retrievalDetails(buildRetrievalDetails(allResults))
                .usage(UsageInfoEntity.builder().build())
                .build();
    }

    /**
     * 构建上下文（含符号元数据）
     *
     * @param results 搜索结果列表
     * @return 上下文字符串
     */
    public String buildContext(List<SearchResultEntity> results) {
        if (results == null || results.isEmpty()) {
            return "";
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < results.size(); i++) {
            SearchResultEntity r = results.get(i);
            sb.append("=== 来源 ").append(i + 1).append(" ===\n");

            // 附加符号元数据
            if (r.getMetadata() != null) {
                Object symbolName = r.getMetadata().get("symbolName");
                Object symbolKind = r.getMetadata().get("symbolKind");
                Object signature = r.getMetadata().get("signature");
                Object filePath = r.getMetadata().get("filePath");
                Object heading = r.getMetadata().get("heading");

                if (filePath != null) {
                    sb.append("文件: ").append(filePath).append("\n");
                }
                if (heading != null) {
                    sb.append("标题: ").append(heading).append("\n");
                }
                if (symbolName != null) {
                    sb.append("符号: ").append(symbolKind != null ? symbolKind : "").append(" ").append(symbolName);
                    if (signature != null) {
                        sb.append(" — ").append(signature);
                    }
                    sb.append("\n");
                }
            }

            sb.append("内容:\n").append(r.getContent()).append("\n\n");
        }

        return sb.toString();
    }

    /**
     * 构建 RAG 提示词
     *
     * @param context 上下文
     * @param query   用户问题
     * @param history 对话历史
     * @return 完整提示词
     */
    public String buildRagPrompt(String context, String query, List<ConversationMessage> history) {
        StringBuilder sb = new StringBuilder();

        // 系统提示
        sb.append("你是一个知识库助手。请根据以下检索到的上下文回答用户的问题。\n\n");
        sb.append("注意事项:\n");
        sb.append("1. 只根据提供的上下文回答，不要编造信息\n");
        sb.append("2. 如果上下文不足以回答问题，请说明\n");
        sb.append("3. 引用来源时标注来源编号\n\n");

        // 对话历史
        if (history != null && !history.isEmpty()) {
            sb.append("=== 对话历史 ===\n");
            for (ConversationMessage msg : history) {
                sb.append(msg.getRole()).append(": ").append(msg.getContent()).append("\n");
            }
            sb.append("\n");
        }

        // 上下文
        sb.append("=== 检索上下文 ===\n");
        sb.append(context);
        sb.append("\n");

        // 用户问题
        sb.append("=== 用户问题 ===\n");
        sb.append(query);

        return sb.toString();
    }

    /**
     * 裁剪上下文以适应 token 限制
     *
     * @param prompt        原始提示词
     * @param contextLimit  模型上下文窗口大小
     * @return 裁剪后的提示词
     */
    public String trimContext(String prompt, int contextLimit) {
        if (prompt == null) {
            return "";
        }

        // 预留 1000 token 给回答
        int maxPromptTokens = contextLimit - 1000;
        if (maxPromptTokens <= 0) {
            maxPromptTokens = 2000;
        }

        // 估算 token 数（近似 4 字符/token）
        int estimatedTokens = prompt.length() / 4;
        if (estimatedTokens <= maxPromptTokens) {
            return prompt;
        }

        // 从上下文中间裁剪
        int maxChars = maxPromptTokens * 4;
        if (prompt.length() <= maxChars) {
            return prompt;
        }

        log.info("裁剪上下文: 原始长度={}, 裁剪至={}", prompt.length(), maxChars);

        // 保留开头和结尾
        int headLen = maxChars / 3;
        int tailLen = maxChars - headLen;
        return prompt.substring(0, headLen) +
                "\n\n[... 上下文已裁剪 ...]\n\n" +
                prompt.substring(prompt.length() - tailLen);
    }

    /**
     * 获取模型上下文窗口大小
     *
     * @param model 模型名称
     * @return 上下文窗口大小（token数）
     */
    public int getModelContextLimit(String model) {
        if (model == null || model.isBlank()) {
            return 4096;
        }

        String lower = model.toLowerCase();
        if (lower.contains("gpt-4")) {
            if (lower.contains("128k")) return 128000;
            if (lower.contains("32k")) return 32768;
            return 8192;
        }
        if (lower.contains("gpt-3.5")) return 16385;
        if (lower.contains("claude-3")) {
            if (lower.contains("200k")) return 200000;
            return 200000;
        }
        if (lower.contains("gemini")) {
            if (lower.contains("pro")) return 32768;
            return 32768;
        }
        if (lower.contains("deepseek")) return 64000;
        if (lower.contains("qwen")) return 32768;
        if (lower.contains("glm")) return 128000;
        if (lower.contains("moonshot")) return 128000;

        // 默认 4K
        return 4096;
    }

    // ==================== 私有方法 ====================

    /**
     * 构建对话请求体
     */
    private Map<String, Object> buildChatRequestBody(String prompt, String model, List<ConversationMessage> history) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("stream", false);

        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", "你是一个知识库助手，请根据提供的上下文回答问题。"));

        // 添加历史对话
        if (history != null) {
            for (ConversationMessage msg : history) {
                messages.add(Map.of("role", msg.getRole(), "content", msg.getContent()));
            }
        }

        messages.add(Map.of("role", "user", "content", prompt));
        body.put("messages", messages);

        return body;
    }

    /**
     * 构建回答实体
     */
    private RagAnswerEntity buildAnswer(ProxyResponseEntity response, List<SearchResultEntity> results) {
        String answer = "";
        UsageInfoEntity usage = UsageInfoEntity.builder().build();

        if (response.isSuccess() && response.getBody() != null) {
            answer = extractAnswer(response.getBody());
            usage = UsageInfoEntity.builder()
                    .promptTokens(response.getPromptTokens())
                    .completionTokens(response.getCompletionTokens())
                    .totalTokens(response.getTotalTokens())
                    .build();
        } else {
            answer = "抱歉，回答生成失败: " + (response.getErrorMessage() != null ? response.getErrorMessage() : "未知错误");
        }

        return RagAnswerEntity.builder()
                .answer(answer)
                .sources(buildSources(results))
                .usage(usage)
                .retrievalDetails(buildRetrievalDetails(results))
                .build();
    }

    /**
     * 从 LLM 响应中提取回答文本
     */
    private String extractAnswer(String responseBody) {
        try {
            var json = com.alibaba.fastjson.JSON.parseObject(responseBody);
            var choices = json.getJSONArray("choices");
            if (choices != null && !choices.isEmpty()) {
                var message = choices.getJSONObject(0).getJSONObject("message");
                if (message != null) {
                    return message.getString("content");
                }
            }
            return responseBody;
        } catch (Exception e) {
            log.warn("解析LLM响应失败: {}", e.getMessage());
            return responseBody;
        }
    }

    /**
     * 构建来源信息列表
     */
    private List<SourceInfoEntity> buildSources(List<SearchResultEntity> results) {
        if (results == null || results.isEmpty()) {
            return List.of();
        }
        List<SourceInfoEntity> sources = new ArrayList<>();
        for (SearchResultEntity r : results) {
            String snippet = r.getContent();
            if (snippet != null && snippet.length() > 200) {
                snippet = snippet.substring(0, 200) + "...";
            }
            sources.add(SourceInfoEntity.builder()
                    .filename(r.getFilename())
                    .score(r.getScore())
                    .snippet(snippet)
                    .build());
        }
        return sources;
    }

    /**
     * 构建检索详情列表
     */
    private List<RetrievalDetailEntity> buildRetrievalDetails(List<SearchResultEntity> results) {
        if (results == null || results.isEmpty()) {
            return List.of();
        }
        List<RetrievalDetailEntity> details = new ArrayList<>();
        for (SearchResultEntity r : results) {
            String snippet = r.getContent();
            if (snippet != null && snippet.length() > 150) {
                snippet = snippet.substring(0, 150) + "...";
            }

            String symbolName = null;
            String symbolKind = null;
            if (r.getMetadata() != null) {
                symbolName = (String) r.getMetadata().get("symbolName");
                symbolKind = (String) r.getMetadata().get("symbolKind");
            }

            details.add(RetrievalDetailEntity.builder()
                    .chunkId(r.getChunkId())
                    .filename(r.getFilename())
                    .score(r.getScore())
                    .vectorScore(r.getScore())
                    .snippet(snippet)
                    .symbolName(symbolName)
                    .symbolKind(symbolKind)
                    .build());
        }
        return details;
    }

    /**
     * 生成后续研究问题
     */
    private String generateFollowUpQuery(String originalQuery, String previousAnswer, String chatModel) {
        try {
            String prompt = "基于原始问题和已有回答，生成一个后续问题来深入研究。\n" +
                    "原始问题: " + originalQuery + "\n" +
                    "已有回答: " + (previousAnswer.length() > 500 ? previousAnswer.substring(0, 500) : previousAnswer) + "\n" +
                    "后续问题（只输出问题本身，不要其他内容）:";

            ProxyRequestEntity request = ProxyRequestEntity.builder()
                    .model(chatModel)
                    .body(buildChatRequestBody(prompt, chatModel, null))
                    .stream(false)
                    .build();

            ProxyResponseEntity response = proxyService.forward(request);
            if (response.isSuccess() && response.getBody() != null) {
                String followUp = extractAnswer(response.getBody());
                return followUp != null ? followUp.trim() : null;
            }
        } catch (Exception e) {
            log.warn("生成后续问题失败: {}", e.getMessage());
        }
        return null;
    }

    /**
     * 对话消息内部类
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ConversationMessage {
        /** 角色: user/assistant/system */
        private String role;

        /** 消息内容 */
        private String content;
    }

    /**
     * 按模式搜索（不依赖 embedding API，keyword 模式直接搜索）
     *
     * @param kbId      知识库ID
     * @param query     查询文本
     * @param topK      返回结果数
     * @param searchMode 搜索模式: keyword/vector/hybrid
     * @return 搜索结果列表
     */
    public List<SearchResultEntity> searchByMode(String kbId, String query, int topK, String searchMode, String embeddingModel) {
        log.info("搜索: kbId={}, mode={}, query={}, topK={}, embeddingModel={}", kbId, searchMode, query, topK, embeddingModel);

        if (searchMode == null) {
            searchMode = "keyword";
        }

        String model = embeddingModel != null ? embeddingModel : "text-embedding-3-small";

        switch (searchMode.toLowerCase()) {
            case "vector":
                try {
                    float[] queryEmbedding = embedderService.embed(query, model);
                    return retrieverService.search(kbId, queryEmbedding, topK);
                } catch (Exception e) {
                    log.warn("向量搜索失败，回退到关键词搜索: {}", e.getMessage());
                    return retrieverService.keywordSearch(kbId, query, topK);
                }
            case "hybrid":
                try {
                    float[] queryEmbedding = embedderService.embed(query, model);
                    return retrieverService.hybridSearch(kbId, query, queryEmbedding, topK, 0.7f, 0.3f);
                } catch (Exception e) {
                    log.warn("混合搜索失败，回退到关键词搜索: {}", e.getMessage());
                    return retrieverService.keywordSearch(kbId, query, topK);
                }
            case "keyword":
            default:
                return retrieverService.keywordSearch(kbId, query, topK);
        }
    }

    /**
     * @deprecated 使用 {@link #searchByMode(String, String, int, String, String)} 代替
     */
    @Deprecated
    public List<SearchResultEntity> searchByMode(String kbId, String query, int topK, String searchMode) {
        return searchByMode(kbId, query, topK, searchMode, null);
    }
}
