package waliapi.xiaofuge.cn.domain.knowledge.service.rag;

import waliapi.xiaofuge.cn.domain.knowledge.service.IRagService;
import waliapi.xiaofuge.cn.domain.knowledge.service.retrieve.strategy.SearchStrategyFactory;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import waliapi.xiaofuge.cn.domain.gateway.model.entity.ProxyRequestEntity;
import waliapi.xiaofuge.cn.domain.gateway.model.entity.ProxyResponseEntity;
import waliapi.xiaofuge.cn.domain.gateway.service.IGatewayService;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.RagAnswerEntity;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.RetrievalDetailEntity;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.SearchResultEntity;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.SourceInfoEntity;
import waliapi.xiaofuge.cn.domain.knowledge.model.valobj.SearchRequestVO;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.UsageInfoEntity;
import waliapi.xiaofuge.cn.domain.knowledge.service.IEmbedderService;
import waliapi.xiaofuge.cn.domain.knowledge.service.IRetrieverService;

import java.util.*;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
public class RagService implements IRagService {

    private final IRetrieverService retrieverService;
    private final IEmbedderService embedderService;
    private final IGatewayService proxyService;
    private final RagContextBuilder contextBuilder;
    private final SearchStrategyFactory searchStrategyFactory;

    public RagService(IRetrieverService retrieverService, IEmbedderService embedderService,
                      IGatewayService proxyService, RagContextBuilder contextBuilder,
                      SearchStrategyFactory searchStrategyFactory) {
        this.retrieverService = retrieverService;
        this.embedderService = embedderService;
        this.proxyService = proxyService;
        this.contextBuilder = contextBuilder;
        this.searchStrategyFactory = searchStrategyFactory;
    }

    /**
     * 标准 RAG 问答
     */
    public RagAnswerEntity ask(String kbId, String query, String embeddingModel,
                                String chatModel, int topK, List<ConversationMessage> history) {
        log.info("RAG问答: kbId={}, query={}, chatModel={}, topK={}", kbId, query, chatModel, topK);

        // 1. 生成查询向量
        float[] queryEmbedding = embedderService.embed(query, embeddingModel);

        // 2. 混合搜索
        List<SearchResultEntity> results = retrieverService.hybridSearch(
                kbId, query, queryEmbedding, topK, 0.7f, 0.3f);

        // 3. 构建上下文与提示词
        String context = contextBuilder.buildContext(results);
        String prompt = contextBuilder.buildRagPrompt(context, query, history);
        prompt = contextBuilder.trimContext(prompt, contextBuilder.getModelContextLimit(chatModel));

        // 4. 调用 LLM
        ProxyResponseEntity response = callLlm(chatModel, prompt, history);

        // 5. 构建回答
        return buildAnswer(response, results);
    }

    /**
     * 可配置搜索参数的 RAG 问答
     */
    public RagAnswerEntity askWithConfig(String kbId, String query, String embeddingModel,
                                          String chatModel, int topK, String searchMode,
                                          float vectorWeight, float keywordWeight,
                                          List<ConversationMessage> history) {
        log.info("可配置RAG问答: kbId={}, mode={}, vectorWeight={}, keywordWeight={}", kbId, searchMode, vectorWeight, keywordWeight);

        boolean needEmbedding = !"keyword".equalsIgnoreCase(searchMode);
        float[] queryEmbedding = needEmbedding ? embedderService.embed(query, embeddingModel) : null;

        // 委托策略工厂路由 + 回退
        List<SearchResultEntity> results = searchStrategyFactory.searchWithFallback(
                SearchRequestVO.builder()
                        .kbId(kbId)
                        .query(query)
                        .queryEmbedding(queryEmbedding)
                        .topK(topK)
                        .vectorWeight(vectorWeight)
                        .keywordWeight(keywordWeight)
                        .searchMode(searchMode)
                        .build());

        String context = contextBuilder.buildContext(results);
        String prompt = contextBuilder.buildRagPrompt(context, query, history);
        prompt = contextBuilder.trimContext(prompt, contextBuilder.getModelContextLimit(chatModel));

        ProxyResponseEntity response = callLlm(chatModel, prompt, history);
        return buildAnswer(response, results);
    }

    /**
     * 多轮深度研究
     */
    public RagAnswerEntity deepResearch(String kbId, String query, String embeddingModel,
                                         String chatModel, int topK, int maxRounds) {
        log.info("深度研究: kbId={}, query={}, maxRounds={}", kbId, query, maxRounds);

        // 整体超时上限：5 分钟
        long startTime = System.currentTimeMillis();
        long maxTotalTimeMs = 5 * 60 * 1000L;

        List<SearchResultEntity> allResults = new ArrayList<>();
        List<ConversationMessage> history = new ArrayList<>();
        history.add(new ConversationMessage("user", query));

        String currentQuery = query;
        StringBuilder accumulatedAnswer = new StringBuilder();

        for (int round = 0; round < maxRounds; round++) {
            // 超时检查
            if (System.currentTimeMillis() - startTime > maxTotalTimeMs) {
                log.warn("深度研究整体超时（{}ms），已完成 {} 轮，提前结束", maxTotalTimeMs, round);
                break;
            }
            log.info("深度研究 第{}轮, query={}", round + 1, currentQuery);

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

            String context = contextBuilder.buildContext(allResults);
            String prompt = contextBuilder.buildRagPrompt(context, query, history);
            prompt = contextBuilder.trimContext(prompt, contextBuilder.getModelContextLimit(chatModel));

            ProxyResponseEntity response = callLlm(chatModel, prompt, history);

            if (response.isSuccess() && response.getBody() != null) {
                String answer = extractAnswer(response.getBody());
                accumulatedAnswer.append(answer);

                if (round < maxRounds - 1) {
                    history.add(new ConversationMessage("assistant", answer));
                    // 超时检查：如果已接近整体超时上限，不再生成追问
                    if (System.currentTimeMillis() - startTime > maxTotalTimeMs - 30000) {
                        log.info("接近整体超时上限，跳过后续追问");
                        break;
                    }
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
     * 按模式搜索
     */
    public List<SearchResultEntity> searchByMode(String kbId, String query, int topK, String searchMode, String embeddingModel) {
        log.info("搜索: kbId={}, mode={}, query={}, topK={}, embeddingModel={}", kbId, searchMode, query, topK, embeddingModel);

        String mode = searchMode != null ? searchMode : "keyword";
        String model = embeddingModel != null ? embeddingModel : "text-embedding-3-small";

        // 需要向量时才生成 embedding
        float[] queryEmbedding = null;
        if (!"keyword".equalsIgnoreCase(mode)) {
            try {
                queryEmbedding = embedderService.embed(query, model);
            } catch (Exception e) {
                log.warn("生成 embedding 失败，将回退到关键词搜索: {}", e.getMessage());
            }
        }

        // 委托策略工厂路由 + 回退
        return searchStrategyFactory.searchWithFallback(
                SearchRequestVO.builder()
                        .kbId(kbId)
                        .query(query)
                        .queryEmbedding(queryEmbedding)
                        .topK(topK)
                        .vectorWeight(0.7f)
                        .keywordWeight(0.3f)
                        .searchMode(mode)
                        .build());
    }

    /**
     * @deprecated 使用 {@link #searchByMode(String, String, int, String, String)} 代替
     */
    @Deprecated
    public List<SearchResultEntity> searchByMode(String kbId, String query, int topK, String searchMode) {
        return searchByMode(kbId, query, topK, searchMode, null);
    }

    // ==================== 私有方法 ====================

    /**
     * 调用 LLM
     */
    private ProxyResponseEntity callLlm(String chatModel, String prompt, List<ConversationMessage> history) {
        ProxyRequestEntity request = ProxyRequestEntity.builder()
                .model(chatModel)
                .body(buildChatRequestBody(prompt, chatModel, history))
                .stream(false)
                .build();
        return proxyService.forward(request);
    }

    /**
     * 构建对话请求体
     */
    private Map<String, Object> buildChatRequestBody(String prompt, String model, List<ConversationMessage> history) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("stream", false);

        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", "你是一个知识库助手，请根据提供的上下文回答问题。"));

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

            ProxyResponseEntity response = callLlm(chatModel, prompt, null);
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
        private String role;
        private String content;
    }
}
