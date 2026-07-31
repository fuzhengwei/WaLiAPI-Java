package waliapi.xiaofuge.cn.domain.knowledge.service.retrieve.strategy;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.SearchResultEntity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 搜索策略工厂
 * <p>
 * 持有所有 SearchStrategy 实现，根据搜索模式路由到对应策略。
 * 提供 fallback 机制：向量/混合搜索失败时回退到关键词搜索。
 */
@Slf4j
@Component
public class SearchStrategyFactory {

    private final Map<String, SearchStrategy> strategyMap;
    private final KeywordSearchStrategy fallbackStrategy;

    public SearchStrategyFactory(List<SearchStrategy> strategies,
                                 KeywordSearchStrategy fallbackStrategy) {
        this.strategyMap = new HashMap<>();
        for (SearchStrategy strategy : strategies) {
            strategyMap.put(strategy.getMode(), strategy);
        }
        this.fallbackStrategy = fallbackStrategy;
        log.info("搜索策略注册完成: {}", strategyMap.keySet());
    }

    /**
     * 获取搜索策略（无回退）
     */
    public SearchStrategy getStrategy(String mode) {
        if (mode == null) {
            mode = "keyword";
        }
        SearchStrategy strategy = strategyMap.get(mode.toLowerCase());
        return strategy != null ? strategy : fallbackStrategy;
    }

    /**
     * 执行搜索（带回退）
     * <p>
     * 向量/混合搜索失败时，自动回退到关键词搜索。
     */
    public List<SearchResultEntity> searchWithFallback(String kbId, String query,
                                                        float[] queryEmbedding, int topK,
                                                        String mode, String embeddingModel,
                                                        float vectorWeight, float keywordWeight) {
        SearchStrategy strategy = getStrategy(mode);

        try {
            return strategy.search(kbId, query, queryEmbedding, topK, vectorWeight, keywordWeight);
        } catch (Exception e) {
            // 向量/混合搜索失败，回退到关键词搜索
            if (!"keyword".equals(strategy.getMode())) {
                log.warn("{} 搜索失败，回退到关键词搜索: {}", strategy.getMode(), e.getMessage());
                return fallbackStrategy.search(kbId, query, null, topK, 0, 0);
            }
            throw e;
        }
    }
}
