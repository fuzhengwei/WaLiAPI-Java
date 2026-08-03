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
public class KbChunkEntity {

    /** 主键ID */
    private String id;

    /** 所属文档ID */
    private String docId;

    /** 所属知识库ID */
    private String kbId;

    /** 分块内容 */
    private String content;

    /** 分块索引（文档内序号） */
    private Integer chunkIndex;

    /** Token数量 */
    private Integer tokenCount;

    /** 嵌入向量（BLOB存储，Java序列化的 float[]） */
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
