package waliapi.xiaofuge.cn.domain.knowledge.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 知识库实体
 * 对应 Rust 版 kb_knowledge_base 表
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KbKnowledgeBaseEntity {

    /** 主键ID */
    private String id;

    /** 知识库名称 */
    private String name;

    /** 知识库描述 */
    private String description;

    /** 标签（JSON数组字符串） */
    private String tags;

    /** 分块大小（字符数） */
    private Integer chunkSize;

    /** 分块重叠（字符数） */
    private Integer chunkOverlap;

    /** 状态: 1=启用, 0=禁用 */
    private Integer status;

    /** 文档数量 */
    private Integer docCount;

    /** 分块数量 */
    private Integer chunkCount;

    /** 总Token数 */
    private Long totalTokens;

    /** 嵌入模型名称 */
    private String embeddingModel;

    /** 嵌入渠道ID */
    private String embeddingChannelId;

    /** 嵌入向量维度 */
    private Integer embeddingDim;

    /** 索引状态: pending/indexing/ready/error */
    private String indexStatus;

    /** 创建时间 */
    private String createdAt;

    /** 更新时间 */
    private String updatedAt;
}
