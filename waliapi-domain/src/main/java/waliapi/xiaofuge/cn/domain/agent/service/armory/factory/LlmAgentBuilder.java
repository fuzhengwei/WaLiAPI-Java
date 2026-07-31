package waliapi.xiaofuge.cn.domain.agent.service.armory.factory;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.google.adk.agents.BaseAgent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
@Component
public class LlmAgentBuilder implements IAgentBuilder {

    @Override
    public String getType() {
        return "llm";
    }

    @Override
    public BaseAgent build(JSONObject config, AgentBuildDelegate delegate) {
        String name = config.getString("name");
        String model = config.getString("model");
        String instruction = config.getString("instruction");
        String description = config.containsKey("description") ? config.getString("description") : name;

        return com.google.adk.agents.LlmAgent.builder()
                .name(name)
                .model(model)
                .instruction(instruction)
                .description(description)
                .build();
    }
}
