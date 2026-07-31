package waliapi.xiaofuge.cn.domain.agent.service.armory.factory;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.google.adk.agents.BaseAgent;

import java.util.ArrayList;
import java.util.List;

/**
 * 复合 Agent 构建器基类
 * <p>
 * SequentialAgent / ParallelAgent / LoopAgent 共享子 Agent 解析逻辑。
 */
public abstract class CompositeAgentBuilder implements IAgentBuilder {

    /**
     * 解析子 Agent 列表（递归构建）
     */
    protected List<BaseAgent> buildSubAgents(JSONObject config, AgentBuildDelegate delegate) {
        List<BaseAgent> subAgents = new ArrayList<>();
        JSONArray agentsArray = config.getJSONArray("subAgents");
        if (agentsArray != null) {
            for (int i = 0; i < agentsArray.size(); i++) {
                subAgents.add(delegate.build(agentsArray.getJSONObject(i)));
            }
        }
        return subAgents;
    }

    /**
     * 解析 name（所有复合 Agent 都有）
     */
    protected String getName(JSONObject config) {
        return config.getString("name");
    }

    /**
     * 解析 description（默认用 name）
     */
    protected String getDescription(JSONObject config) {
        String name = config.getString("name");
        return config.containsKey("description") ? config.getString("description") : name;
    }
}
