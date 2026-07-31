package waliapi.xiaofuge.cn.domain.agent.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import waliapi.xiaofuge.cn.domain.agent.adapter.port.IAgentRepository;
import waliapi.xiaofuge.cn.domain.agent.model.entity.AgentConfigEntity;
import waliapi.xiaofuge.cn.domain.channel.adapter.port.IChannelRepository;
import waliapi.xiaofuge.cn.domain.channel.model.entity.ApiKeyEntity;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Agent 对话服务 — 通过 WaLiAPI 网关调用 LLM，不直连 Google ADK。
 * 保持会话历史以实现多轮对话。
 */
@Slf4j
@Component
public class AgentChatService {

    private final AgentArmoryService armoryService;
    private final IAgentRepository agentRepository;
    private final IChannelRepository channelRepository;
    private final RestTemplate restTemplate = new RestTemplate();
    private final ConcurrentHashMap<String, List<JSONObject>> sessionMessages = new ConcurrentHashMap<>();

    public AgentChatService(AgentArmoryService armoryService,
                            IAgentRepository agentRepository,
                            IChannelRepository channelRepository) {
        this.armoryService = armoryService;
        this.agentRepository = agentRepository;
        this.channelRepository = channelRepository;
    }

    /**
     * Create a new session for an agent.
     */
    public String createSession(String agentId, String userId) {
        String sessionId = UUID.randomUUID().toString();
        sessionMessages.put(sessionId, new CopyOnWriteArrayList<>());

        // 从 agent 配置加载 system prompt
        AgentConfigEntity config = agentRepository.getAgentByAgentId(agentId);
        if (config != null && config.getConfigJson() != null) {
            JSONObject cfg = JSON.parseObject(config.getConfigJson());
            String instruction = cfg.getString("instruction");
            if (instruction != null && !instruction.isEmpty()) {
                JSONObject sysMsg = new JSONObject();
                sysMsg.put("role", "system");
                sysMsg.put("content", instruction);
                sessionMessages.get(sessionId).add(sysMsg);
            }
        }

        log.info("Created session {} for agent {}", sessionId, agentId);
        return sessionId;
    }

    /**
     * 获取一个可用的 API key（取第一个 status=1 的）
     */
    private String getAvailableApiKey() {
        try {
            List<ApiKeyEntity> keys = channelRepository.getAllApiKeys();
            if (keys != null) {
                for (ApiKeyEntity key : keys) {
                    if (key.getStatus() != null && key.getStatus() == 1 && key.getKey() != null) {
                        return key.getKey();
                    }
                }
                // 没有启用的，取第一个有 key 的
                for (ApiKeyEntity key : keys) {
                    if (key.getKey() != null && !key.getKey().isEmpty()) {
                        return key.getKey();
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Failed to get API keys: {}", e.getMessage());
        }
        return null;
    }

    /**
     * Send a message and get synchronous response via WaLiAPI gateway.
     */
    public String handleMessage(String agentId, String sessionId, String userId, String message) {
        // 确保 session 存在
        if (!sessionMessages.containsKey(sessionId)) {
            createSession(agentId, userId);
        }

        List<JSONObject> messages = sessionMessages.get(sessionId);

        // 添加用户消息
        JSONObject userMsg = new JSONObject();
        userMsg.put("role", "user");
        userMsg.put("content", message);
        messages.add(userMsg);

        // 获取 agent 配置中的 model
        AgentConfigEntity config = agentRepository.getAgentByAgentId(agentId);
        String model = "agnes-2.0-flash"; // 默认模型
        if (config != null && config.getConfigJson() != null) {
            JSONObject cfg = JSON.parseObject(config.getConfigJson());
            String cfgModel = cfg.getString("model");
            if (cfgModel != null && !cfgModel.isEmpty()) {
                model = cfgModel;
            }
        }

        // 构造 OpenAI 兼容请求
        JSONObject request = new JSONObject();
        request.put("model", model);
        request.put("messages", messages);
        request.put("stream", false);

        try {
            // 获取可用 API key
            String apiKey = getAvailableApiKey();
            if (apiKey == null) {
                return "未找到可用的 API Key，请在管理后台创建 API Key。";
            }

            // 调用 WaLiAPI-Java 本地网关
            String url = "http://localhost:8899/v1/chat/completions";
            org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
            headers.setContentType(org.springframework.http.MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + apiKey);

            org.springframework.http.HttpEntity<String> entity =
                    new org.springframework.http.HttpEntity<>(request.toJSONString(), headers);

            String response = restTemplate.postForObject(url, entity, String.class);
            if (response == null) {
                return "网关返回空响应";
            }

            JSONObject respJson = JSON.parseObject(response);
            // OpenAI 格式: choices[0].message.content
            String content = respJson.getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content");

            // 添加助手回复到历史
            JSONObject asstMsg = new JSONObject();
            asstMsg.put("role", "assistant");
            asstMsg.put("content", content);
            messages.add(asstMsg);

            return content;
        } catch (Exception e) {
            log.error("Agent chat error: {}", e.getMessage(), e);
            return "对话失败: " + e.getMessage();
        }
    }

    /**
     * Send a message with streaming (SSE) callbacks.
     */
    public void handleMessageStream(String agentId, String sessionId, String userId,
                                     String message,
                                     java.util.function.Consumer<String> onChunk,
                                     java.util.function.Consumer<Throwable> onError,
                                     Runnable onComplete) {
        try {
            String response = handleMessage(agentId, sessionId, userId, message);
            onChunk.accept(response);
            onComplete.run();
        } catch (Exception e) {
            onError.accept(e);
        }
    }
}
