package waliapi.xiaofuge.cn.domain.agent.service.armory.factory;

import com.alibaba.fastjson.JSONObject;
import com.google.adk.agents.BaseAgent;
import com.google.adk.agents.ParallelAgent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 并行执行 Agent 构建器
 */
@Slf4j
@Component
public class ParallelAgentBuilder extends CompositeAgentBuilder {

    @Override
    public String getType() {
        return "parallel";
    }

    @Override
    public BaseAgent build(JSONObject config, AgentBuildDelegate delegate) {
        return ParallelAgent.builder()
                .name(getName(config))
                .description(getDescription(config))
                .subAgents(buildSubAgents(config, delegate))
                .build();
    }
}
