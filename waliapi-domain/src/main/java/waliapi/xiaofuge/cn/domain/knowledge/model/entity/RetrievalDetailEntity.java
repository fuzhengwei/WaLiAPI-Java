package waliapi.xiaofuge.cn.domain.knowledge.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RetrievalDetailEntity {

    /** 分块ID */
    private String chunkId;

    /** 文件名 */
    private String filename;

    /** 综合分数 */
    private Float score;

    /** 向量搜索分数 */
    private Float vectorScore;

    /** 关键词搜索分数 */
    private Float keywordScore;

    /** 内容片段 */
    private String snippet;

    /** 符号名称（代码类型知识库） */
    private String symbolName;

    /** 符号类型: function/class/method/variable */
    private String symbolKind;
}
