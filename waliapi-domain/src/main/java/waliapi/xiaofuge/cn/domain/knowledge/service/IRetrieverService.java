package waliapi.xiaofuge.cn.domain.knowledge.service;

import waliapi.xiaofuge.cn.domain.knowledge.model.entity.SearchResultEntity;

import java.util.List;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
public interface IRetrieverService {
    List<SearchResultEntity> search(String kbId, float[] queryEmbedding, int topK);
    List<SearchResultEntity> keywordSearch(String kbId, String query, int topK);
    List<SearchResultEntity> hybridSearch(String kbId, String query, float[] queryEmbedding,
                                           int topK, float vectorWeight, float keywordWeight);
    List<SearchResultEntity> searchAll(float[] queryEmbedding, int topK, boolean mcpOnly);
    float cosineSimilarity(float[] a, float[] b);
    String buildFtsQuery(String query);
}
