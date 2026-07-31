package waliapi.xiaofuge.cn.domain.agent.service.armory.factory;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.google.adk.agents.BaseAgent;

import java.util.ArrayList;
import java.util.List;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@FunctionalInterface
public interface AgentBuildDelegate {

    /**
     * 递归构建子 Agent
     */
    BaseAgent build(JSONObject config);
}
