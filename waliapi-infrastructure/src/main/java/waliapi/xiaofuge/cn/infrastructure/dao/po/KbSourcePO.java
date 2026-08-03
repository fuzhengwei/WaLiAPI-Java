package waliapi.xiaofuge.cn.infrastructure.dao.po;

import lombok.Data;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Data
public class KbSourcePO {

    /** 主键ID */
    private String id;

    /** 所属知识库ID */
    private String kbId;

    /** 来源类型: git/url/local_dir */
    private String sourceType;

    /** 来源URL */
    private String sourceUrl;

    /** 来源路径 */
    private String sourcePath;

    /** 分支 */
    private String branch;

    /** 状态 */
    private String status;

    /** 文件数量 */
    private Integer fileCount;

    /** 错误信息 */
    private String error;

    /** 创建时间 */
    private String createdAt;

    /** 更新时间 */
    private String updatedAt;
}
