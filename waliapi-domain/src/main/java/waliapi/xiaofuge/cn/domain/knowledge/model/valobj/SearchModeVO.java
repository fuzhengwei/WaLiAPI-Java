package waliapi.xiaofuge.cn.domain.knowledge.model.valobj;

import lombok.Getter;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Getter
public enum SearchModeVO {

    /** 混合搜索（向量 + 关键词） */
    HYBRID("hybrid", "混合搜索"),

    /** 向量搜索（语义相似度） */
    VECTOR("vector", "向量搜索"),

    /** 关键词搜索（MySQL FULLTEXT） */
    KEYWORD("keyword", "关键词搜索");

    private final String code;
    private final String info;

    SearchModeVO(String code, String info) {
        this.code = code;
        this.info = info;
    }
}
