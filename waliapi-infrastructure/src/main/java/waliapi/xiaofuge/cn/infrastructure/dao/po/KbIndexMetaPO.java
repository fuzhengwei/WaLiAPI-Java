package waliapi.xiaofuge.cn.infrastructure.dao.po;

import lombok.Data;

/**
 * 索引元数据PO
 * 对应 kb_index_meta 表
 */
@Data
public class KbIndexMetaPO {

    /** 知识库ID（主键） */
    private String kbId;

    /** 索引类型: hnsw */
    private String indexType;

    /** 向量维度 */
    private Integer embeddingDim;

    /** 分块数量 */
    private Integer chunkCount;

    /** 索引文件路径 */
    private String indexPath;

    /** 构建时间 */
    private String builtAt;

    /** 状态: none/building/ready/error */
    private String status;
}
