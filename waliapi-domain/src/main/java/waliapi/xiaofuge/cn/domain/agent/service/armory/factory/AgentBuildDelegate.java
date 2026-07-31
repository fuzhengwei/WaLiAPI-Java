package waliapi.xiaofuge.cn.domain.agent.service.armory.factory;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.google.adk.agents.BaseAgent;

import java.util.ArrayList;
import java.util.List;

/**
 * Agent 构建委托
 * <p>
 * 复合 Agent（Sequential/Parallel/Loop）需要递归构建子 Agent，
 * 通过此委托回调到 AgentArmoryService.buildAgent()，避免循环依赖。
 */
@FunctionalInterface
public interface AgentBuildDelegate {

    /**
     * 递归构建子 Agent
     */
    BaseAgent build(JSONObject config);
}
