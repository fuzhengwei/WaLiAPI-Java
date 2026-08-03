package waliapi.xiaofuge.cn.domain.knowledge.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 检索请求值对象。
 * <p>
 * 封装知识库检索所需的全部参数，消除 SearchStrategy 长参数列表，
 * 并使 keyword 模式下 queryEmbedding 可为 null 的语义显式化。
 *
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearchRequestVO {

    /** 知识库 ID */
    private String kbId;

    /** 查询文本 */
    private String query;

    /** 查询向量（keyword 模式可为 null） */
    private float[] queryEmbedding;

    /** 返回条数 */
    private int topK;

    /** 向量权重（hybrid 模式使用） */
    private float vectorWeight;

    /** 关键词权重（hybrid 模式使用） */
    private float keywordWeight;

    /** 搜索模式：hybrid / vector / keyword */
    private String searchMode;
}
