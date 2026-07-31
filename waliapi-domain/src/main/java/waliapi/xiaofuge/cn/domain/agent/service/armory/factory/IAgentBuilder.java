package waliapi.xiaofuge.cn.domain.agent.service.armory.factory;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.google.adk.agents.BaseAgent;

import java.util.ArrayList;
import java.util.List;

/**
 * Agent 构建器接口
 * <p>
 * 每种 Agent 类型（LLM/Sequential/Parallel/Loop）实现此接口，
 * 由 AgentArmoryService 根据 AgentTypeVO 路由到对应构建器。
 */
public interface IAgentBuilder {

    /**
     * 获取此构建器支持的 Agent 类型
     */
    String getType();

    /**
     * 构建 Agent
     */
    BaseAgent build(JSONObject config, AgentBuildDelegate delegate);
}
