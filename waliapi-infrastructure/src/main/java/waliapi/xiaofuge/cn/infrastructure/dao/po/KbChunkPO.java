package waliapi.xiaofuge.cn.infrastructure.dao.po;

import lombok.Data;

/**
 * 知识库分块PO
 * 对应 kb_chunks 表
 * embedding 字段为 BLOB，存储 float[] 的二进制数据
 */
@Data
public class KbChunkPO {

    /** 主键ID */
    private String id;

    /** 所属文档ID */
    private String docId;

    /** 所属知识库ID */
    private String kbId;

    /** 分块内容 */
    private String content;

    /** 分块索引 */
    private Integer chunkIndex;

    /** Token数量 */
    private Integer tokenCount;

    /** 嵌入向量（BLOB，float[] 的二进制数据） */
    private byte[] embedding;

    /** 分块类型: text/heading/code */
    private String chunkType;

    /** 语言 */
    private String language;

    /** 元数据（JSON字符串） */
    private String metadata;

    /** 创建时间 */
    private String createdAt;
}
