package waliapi.xiaofuge.cn.domain.agent.service;

import org.springframework.stereotype.Component;

import com.google.adk.agents.BaseAgent;
import com.google.adk.agents.LlmAgent;
import com.google.adk.agents.SequentialAgent;
import com.google.adk.agents.ParallelAgent;
import com.google.adk.agents.LoopAgent;
import com.google.adk.runner.InMemoryRunner;
import com.google.common.collect.ImmutableList;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import lombok.extern.slf4j.Slf4j;
import waliapi.xiaofuge.cn.domain.agent.adapter.port.IAgentRepository;
import waliapi.xiaofuge.cn.domain.agent.model.entity.AgentConfigEntity;
import waliapi.xiaofuge.cn.domain.agent.model.entity.AgentRegisterEntity;
import waliapi.xiaofuge.cn.domain.agent.model.valobj.AgentTypeVO;
import waliapi.xiaofuge.cn.types.exception.AppException;
import waliapi.xiaofuge.cn.types.enums.ResponseCode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class AgentArmoryService {

    private final IAgentRepository agentRepository;
    private final Map<String, AgentRegisterEntity> registry = new ConcurrentHashMap<>();

    public AgentArmoryService(IAgentRepository agentRepository) {
        this.agentRepository = agentRepository;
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

    private BaseAgent buildAgent(JSONObject config) {
        String type = config.getString("type");
        if (type == null) type = "llm";

        AgentTypeVO agentType = AgentTypeVO.LLM;
        for (AgentTypeVO t : AgentTypeVO.values()) {
            if (t.getValue().equals(type)) {
                agentType = t;
                break;
            }
        }

        switch (agentType) {
            case LLM:
                return buildLlmAgent(config);
            case SEQUENTIAL:
                return buildSequentialAgent(config);
            case PARALLEL:
                return buildParallelAgent(config);
            case LOOP:
                return buildLoopAgent(config);
            default:
                return buildLlmAgent(config);
        }
    }

    private LlmAgent buildLlmAgent(JSONObject config) {
        String name = config.getString("name");
        String model = config.getString("model");
        String instruction = config.getString("instruction");
        String description = config.containsKey("description") ? config.getString("description") : name;

        return LlmAgent.builder()
                .name(name)
                .model(model)
                .instruction(instruction)
                .description(description)
                .build();
    }

    private SequentialAgent buildSequentialAgent(JSONObject config) {
        String name = config.getString("name");
        String description = config.containsKey("description") ? config.getString("description") : name;

        List<BaseAgent> subAgents = new ArrayList<>();
        com.alibaba.fastjson.JSONArray agentsArray = config.getJSONArray("subAgents");
        if (agentsArray != null) {
            for (int i = 0; i < agentsArray.size(); i++) {
                subAgents.add(buildAgent(agentsArray.getJSONObject(i)));
            }
        }

        return SequentialAgent.builder()
                .name(name)
                .description(description)
                .subAgents(subAgents)
                .build();
    }

    private ParallelAgent buildParallelAgent(JSONObject config) {
        String name = config.getString("name");
        String description = config.containsKey("description") ? config.getString("description") : name;

        List<BaseAgent> subAgents = new ArrayList<>();
        com.alibaba.fastjson.JSONArray agentsArray = config.getJSONArray("subAgents");
        if (agentsArray != null) {
            for (int i = 0; i < agentsArray.size(); i++) {
                subAgents.add(buildAgent(agentsArray.getJSONObject(i)));
            }
        }

        return ParallelAgent.builder()
                .name(name)
                .description(description)
                .subAgents(subAgents)
                .build();
    }

    private LoopAgent buildLoopAgent(JSONObject config) {
        String name = config.getString("name");
        String description = config.containsKey("description") ? config.getString("description") : name;
        int maxIterations = config.getIntValue("maxIterations");

        List<BaseAgent> subAgents = new ArrayList<>();
        com.alibaba.fastjson.JSONArray agentsArray = config.getJSONArray("subAgents");
        if (agentsArray != null) {
            for (int i = 0; i < agentsArray.size(); i++) {
                subAgents.add(buildAgent(agentsArray.getJSONObject(i)));
            }
        }

        return LoopAgent.builder()
                .name(name)
                .description(description)
                .subAgents(subAgents)
                .maxIterations(maxIterations)
                .build();
    }
}
