package waliapi.xiaofuge.cn.domain.agent.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;
/**
 * @author xiaofuge bugstack.cn @小傅哥
 */

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentConfigEntity {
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
    private List<String> tools;
    private Map<String, Object> metadata;
    private Integer enabled;
    private Integer status;
    private String createdAt;
    private String updatedAt;
}
