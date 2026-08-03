package waliapi.xiaofuge.cn.domain.knowledge.service;

import waliapi.xiaofuge.cn.domain.knowledge.model.entity.SearchResultEntity;

import java.util.List;
import java.util.Map;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
public interface IIndexService {
    Map<String, Object> buildIndex(String kbId);
    Map<String, String> getIndexStatus(String kbId);
    Map<String, Object> dropIndex(String kbId);
    List<SearchResultEntity> searchWithIndex(String kbId, float[] queryVector, int topK);
}
