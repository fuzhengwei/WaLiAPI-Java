package waliapi.xiaofuge.cn.domain.agent.service.armory.factory;

import com.alibaba.fastjson.JSONObject;
import com.google.adk.agents.BaseAgent;
import com.google.adk.agents.LoopAgent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
@Component
public class LoopAgentBuilder extends CompositeAgentBuilder {

    @Override
    public String getType() {
        return "loop";
    }

    @Override
    public BaseAgent build(JSONObject config, AgentBuildDelegate delegate) {
        int maxIterations = config.getIntValue("maxIterations");

        return LoopAgent.builder()
                .name(getName(config))
                .description(getDescription(config))
                .subAgents(buildSubAgents(config, delegate))
                .maxIterations(maxIterations)
                .build();
    }
}
