package waliapi.xiaofuge.cn.domain.knowledge.service.retrieve.strategy;

import waliapi.xiaofuge.cn.domain.knowledge.model.entity.SearchResultEntity;

import java.util.List;

/**
 * 搜索策略接口
 * <p>
 * 每种搜索模式（vector/keyword/hybrid）实现此接口，
 * 由 RagService 根据搜索模式路由到对应策略。
 */
public interface SearchStrategy {

    /**
     * 获取此策略的搜索模式名称
     */
    String getMode();

    /**
     * 执行搜索
     *
     * @param kbId           知识库 ID
     * @param query           查询文本
     * @param queryEmbedding  查询向量（keyword 模式可为 null）
     * @param topK            返回条数
     * @param vectorWeight    向量权重（hybrid 模式使用）
     * @param keywordWeight    关键词权重（hybrid 模式使用）
     * @return 搜索结果列表
     */
    List<SearchResultEntity> search(String kbId, String query, float[] queryEmbedding,
                                     int topK, float vectorWeight, float keywordWeight);
}
