package waliapi.xiaofuge.cn.domain.agent.service.armory;


import com.google.adk.agents.BaseAgent;
import com.google.adk.runner.InMemoryRunner;
import com.google.common.collect.ImmutableList;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import lombok.extern.slf4j.Slf4j;
import waliapi.xiaofuge.cn.domain.agent.adapter.repository.IAgentRepository;
import waliapi.xiaofuge.cn.domain.agent.model.entity.AgentConfigEntity;
import waliapi.xiaofuge.cn.domain.agent.model.entity.AgentRegisterEntity;
import waliapi.xiaofuge.cn.domain.agent.service.IAgentArmoryService;
import waliapi.xiaofuge.cn.domain.agent.service.armory.factory.AgentBuildDelegate;
import waliapi.xiaofuge.cn.domain.agent.service.armory.factory.IAgentBuilder;
import waliapi.xiaofuge.cn.types.exception.AppException;
import waliapi.xiaofuge.cn.types.enums.ResponseCode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
public class AgentArmoryService implements IAgentArmoryService {

    /** 默认 LLM agent 配置模板（agent 缺失 configJson 时兜底） */
    private static final String DEFAULT_LLM_CONFIG_TEMPLATE =
            "{\"type\":\"llm\",\"name\":\"%s\",\"model\":\"gemini-2.0-flash\",\"instruction\":\"You are a helpful assistant.\"}";

    private final IAgentRepository agentRepository;
    private final Map<String, IAgentBuilder> builderMap;
    private final Map<String, AgentRegisterEntity> registry = new ConcurrentHashMap<>();

    public AgentArmoryService(IAgentRepository agentRepository,
                              List<IAgentBuilder> builders) {
        this.agentRepository = agentRepository;

        // 构建构建器注册表
        this.builderMap = new HashMap<>();
        for (IAgentBuilder builder : builders) {
            builderMap.put(builder.getType(), builder);
        }
        log.info("Agent 构建器注册完成: {}", builderMap.keySet());
    }

    public AgentRegisterEntity assemble(String agentId) {
        AgentConfigEntity config = agentRepository.getAgentByAgentId(agentId);
        if (config == null) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "Agent not found: " + agentId);
        }
        return assemble(config);
    }

    public AgentRegisterEntity assemble(AgentConfigEntity config) {
        log.info("Assembling agent: {}", config.getAgentId());

        String configJsonStr = config.getConfigJson();
        if (configJsonStr == null || configJsonStr.trim().isEmpty()) {
            configJsonStr = String.format(
                    "{\"type\":\"llm\",\"name\":\"%s\",\"model\":\"gemini-2.0-flash\",\"instruction\":\"You are a helpful assistant.\"}",
                    config.getAgentName() != null ? config.getAgentName() : config.getAgentId());
            log.warn("Agent {} has no configJson, using default LLM config", config.getAgentId());
        }

        JSONObject configJson = JSON.parseObject(configJsonStr);
        BaseAgent agent = buildAgent(configJson);
        String appName = config.getAppName() != null ? config.getAppName() : config.getAgentId();

        InMemoryRunner runner = new InMemoryRunner(agent, appName, ImmutableList.of());

        AgentRegisterEntity register = AgentRegisterEntity.builder()
                .appName(appName)
                .agentId(config.getAgentId())
                .agentName(config.getAgentName())
                .agentDesc(config.getAgentDesc())
                .runner(runner)
                .build();

        registry.put(config.getAgentId(), register);
        log.info("Agent {} assembled and registered", config.getAgentId());
        return register;
    }

    public AgentRegisterEntity getRegistered(String agentId) {
        AgentRegisterEntity register = registry.get(agentId);
        if (register == null) {
            return assemble(agentId);
        }
        return register;
    }

    public void unregister(String agentId) {
        registry.remove(agentId);
    }

    public List<AgentRegisterEntity> listRegistered() {
        return new ArrayList<>(registry.values());
    }

    /**
     * 构建 Agent（支持递归）
     * <p>
     * 根据 config.type 从构建器注册表中查找对应 IAgentBuilder，
     * 通过 AgentBuildDelegate 回调实现递归构建子 Agent。
     */
    private BaseAgent buildAgent(JSONObject config) {
        String type = config.getString("type");
        if (type == null) type = "llm";

        IAgentBuilder builder = builderMap.get(type);
        if (builder == null) {
            // 默认使用 LLM 构建器
            builder = builderMap.get("llm");
        }

        // 递归构建委托：子 Agent 的构建回调到本方法
        AgentBuildDelegate delegate = subConfig -> buildAgent(subConfig);

        return builder.build(config, delegate);
    }
}
