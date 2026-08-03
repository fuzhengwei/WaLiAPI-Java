package waliapi.xiaofuge.cn.domain.knowledge.service.retrieve.strategy;

import lombok.extern.slf4j.Slf4j;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.SearchResultEntity;
import waliapi.xiaofuge.cn.domain.knowledge.model.valobj.SearchRequestVO;
import waliapi.xiaofuge.cn.domain.knowledge.service.IRetrieverService;

import java.util.List;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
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
    public List<SearchResultEntity> search(SearchRequestVO request) {
        return retrieverService.hybridSearch(
                request.getKbId(), request.getQuery(), request.getQueryEmbedding(),
                request.getTopK(), request.getVectorWeight(), request.getKeywordWeight());
    }
}
