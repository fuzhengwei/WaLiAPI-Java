package waliapi.xiaofuge.cn.infrastructure.dao.po;

import lombok.Data;
/**
 * @author xiaofuge bugstack.cn @小傅哥
 */

@Data
public class AgentConfigPO {
    private String id;
    private String agentId;
    private String name;
    private String agentName;
    private String agentDesc;
    private String appName;
    private String systemPrompt;
    private String description;
    private String model;
    private String configJson;
    private String tools;          // JSON string
    private String metadata;       // JSON string
    private Integer enabled;
    private String createdAt;
    private String updatedAt;
}
