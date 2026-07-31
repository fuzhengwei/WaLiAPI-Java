package waliapi.xiaofuge.cn.domain.knowledge.service.retrieve.strategy;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.SearchResultEntity;
import waliapi.xiaofuge.cn.domain.knowledge.service.IRetrieverService;

import java.util.List;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
@Component
public class HybridSearchStrategy implements SearchStrategy {

    private final IRetrieverService retrieverService;

    public HybridSearchStrategy(IRetrieverService retrieverService) {
        this.retrieverService = retrieverService;
    }

    @Override
    public String getMode() {
        return "hybrid";
    }

    @Override
    public List<SearchResultEntity> search(String kbId, String query, float[] queryEmbedding,
                                            int topK, float vectorWeight, float keywordWeight) {
        return retrieverService.hybridSearch(kbId, query, queryEmbedding, topK, vectorWeight, keywordWeight);
    }
}
