package waliapi.xiaofuge.cn.infrastructure.dao.po;

import lombok.Data;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Data
public class KbDocumentPO {

    /** 主键ID */
    private String id;

    /** 所属知识库ID */
    private String kbId;

    /** 文档名称 */
    private String name;

    /** 来源类型: file/url/text */
    private String sourceType;

    /** 来源路径 */
    private String sourcePath;

    /** 文档状态: pending/processing/ready/error */
    private String status;

    /** 分块数量 */
    private Integer chunkCount;

    /** 总Token数 */
    private Integer totalTokens;

    /** 错误信息 */
    private String errorMessage;

    /** 创建时间 */
    private String createdAt;

    /** 更新时间 */
    private String updatedAt;
}
