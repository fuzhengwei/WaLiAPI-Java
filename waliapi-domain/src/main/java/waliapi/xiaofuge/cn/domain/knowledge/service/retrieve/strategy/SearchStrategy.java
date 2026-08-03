package waliapi.xiaofuge.cn.domain.knowledge.service.retrieve.strategy;

import waliapi.xiaofuge.cn.domain.knowledge.model.entity.SearchResultEntity;
import waliapi.xiaofuge.cn.domain.knowledge.model.valobj.SearchRequestVO;

import java.util.List;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
public interface SearchStrategy {

    /**
     * 获取此策略的搜索模式名称
     */
    String getMode();

    /**
     * 执行搜索
     *
     * @param request 检索请求（含 kbId、query、queryEmbedding、topK、权重等）
     * @return 搜索结果列表
     */
    List<SearchResultEntity> search(SearchRequestVO request);

    /**
     * 是否作为回退策略。keyword 策略默认返回 true，其余返回 false。
     * 工厂据此选择回退目标，避免依赖具体实现类。
     */
    default boolean isFallback() {
        return false;
    }
}
