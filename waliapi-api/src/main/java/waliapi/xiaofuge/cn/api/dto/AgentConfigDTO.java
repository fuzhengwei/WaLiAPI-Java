package waliapi.xiaofuge.cn.api.dto;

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
public class AgentConfigDTO {
    private String id;
    private String agentId;
    private String agentName;
    private String agentDesc;
    private String appName;
    private String configJson;
    private Integer status;
    private String createdAt;
    private String updatedAt;
}
