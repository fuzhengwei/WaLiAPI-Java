package waliapi.xiaofuge.cn.domain.agent.model.entity;

import com.google.adk.runner.InMemoryRunner;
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
public class AgentRegisterEntity {
    private String appName;
    private String agentId;
    private String agentName;
    private String agentDesc;
    private InMemoryRunner runner;
}
