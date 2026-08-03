package waliapi.xiaofuge.cn.infrastructure.dao.po;

import lombok.Data;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Data
public class KbKnowledgeBasePO {

    /** 主键ID */
    private String id;

    /** 知识库名称 */
    private String name;

    /** 知识库描述 */
    private String description;

    /** 标签（JSON数组字符串） */
    private String tags;

    /** 分块大小 */
    private Integer chunkSize;

    /** 分块重叠 */
    private Integer chunkOverlap;

    /** 状态: 1=启用, 0=禁用 */
    private Integer status;

    /** 嵌入模型名称 */
    private String embeddingModel;

    /** 嵌入渠道ID */
    private String embeddingChannelId;

    /** 嵌入向量维度 */
    private Integer embeddingDim;

    /** 文档数量 */
    private Integer docCount;

    /** 分块数量 */
    private Integer chunkCount;

    /** 总 Token 数 */
    private Long totalTokens;

    /** 索引状态: none/pending/indexing/ready/error */
    private String indexStatus;

    /** 创建时间 */
    private String createdAt;

    /** 更新时间 */
    private String updatedAt;
}
