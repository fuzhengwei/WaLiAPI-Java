package waliapi.xiaofuge.cn.domain.knowledge.service.retrieve.strategy;

import lombok.extern.slf4j.Slf4j;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.SearchResultEntity;
import waliapi.xiaofuge.cn.domain.knowledge.model.valobj.SearchRequestVO;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
public class SearchStrategyFactory {

    private final Map<String, SearchStrategy> strategyMap;
    private final SearchStrategy fallbackStrategy;

    public SearchStrategyFactory(List<SearchStrategy> strategies) {
        this.strategyMap = new HashMap<>();
        SearchStrategy fallback = null;
        for (SearchStrategy strategy : strategies) {
            strategyMap.put(strategy.getMode(), strategy);
            // 标记为回退策略的优先选中 keyword，避免工厂依赖具体类
            if (strategy.isFallback() && fallback == null) {
                fallback = strategy;
            }
        }
        this.fallbackStrategy = fallback != null ? fallback
                : strategyMap.getOrDefault("keyword", strategies.isEmpty() ? null : strategies.get(0));
        log.info("搜索策略注册完成: {}", strategyMap.keySet());
    }

    /**
     * 获取搜索策略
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
     * 向量/混合搜索失败时，自动回退到回退策略（默认关键词搜索）。
     */
    public List<SearchResultEntity> searchWithFallback(SearchRequestVO request) {
        SearchStrategy strategy = getStrategy(request.getSearchMode());

        try {
            return strategy.search(request);
        } catch (Exception e) {
            if (!fallbackStrategy.getMode().equals(strategy.getMode())) {
                log.warn("{} 搜索失败，回退到 {} 搜索: {}", strategy.getMode(), fallbackStrategy.getMode(), e.getMessage());
                return fallbackStrategy.search(request);
            }
            throw e;
        }
    }
}
