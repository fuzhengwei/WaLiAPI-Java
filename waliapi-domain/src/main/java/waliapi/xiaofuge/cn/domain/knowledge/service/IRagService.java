package waliapi.xiaofuge.cn.domain.knowledge.service;

import waliapi.xiaofuge.cn.domain.knowledge.model.entity.RagAnswerEntity;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.SearchResultEntity;
import waliapi.xiaofuge.cn.domain.knowledge.service.rag.RagService.ConversationMessage;

import java.util.List;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
public interface IRagService {
    RagAnswerEntity ask(String kbId, String query, String embeddingModel,
                        String chatModel, int topK, List<ConversationMessage> history);
    RagAnswerEntity askWithConfig(String kbId, String query, String embeddingModel,
                                   String chatModel, int topK, String searchMode,
                                   float vectorWeight, float keywordWeight,
                                   List<ConversationMessage> history);
    RagAnswerEntity deepResearch(String kbId, String query, String embeddingModel,
                                  String chatModel, int topK, int maxRounds);
    List<SearchResultEntity> searchByMode(String kbId, String query, int topK,
                                           String searchMode, String embeddingModel);
    @Deprecated
    List<SearchResultEntity> searchByMode(String kbId, String query, int topK, String searchMode);
}
