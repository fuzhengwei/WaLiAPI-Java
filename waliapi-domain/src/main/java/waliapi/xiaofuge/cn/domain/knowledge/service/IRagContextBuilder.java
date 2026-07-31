package waliapi.xiaofuge.cn.domain.knowledge.service;

import waliapi.xiaofuge.cn.domain.knowledge.model.entity.SearchResultEntity;
import waliapi.xiaofuge.cn.domain.knowledge.service.rag.RagService.ConversationMessage;

import java.util.List;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
public interface IRagContextBuilder {
    String buildContext(List<SearchResultEntity> results);
    String buildRagPrompt(String context, String query, List<ConversationMessage> history);
    String trimContext(String prompt, int contextLimit);
    int getModelContextLimit(String model);
}
