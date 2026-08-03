package waliapi.xiaofuge.cn.infrastructure.dao.po;

import lombok.Data;
/**
 * @author xiaofuge bugstack.cn @小傅哥
 */

@Data
public class ApiKeyPO {
    private String id;
    private String name;
    private String key;
    private Integer status;
    private String allowedModels;   // JSON string
    private String allowedChannels; // JSON string
    private Long quotaLimit;
    private Long quotaUsed;
    private String expiresAt;
    private String createdAt;
    private String updatedAt;
}
