package waliapi.xiaofuge.cn.domain.agent.service.armory.factory;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.google.adk.agents.BaseAgent;

import java.util.ArrayList;
import java.util.List;

/**
 * @author xiaofuge bugstack.cn @小傅哥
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
