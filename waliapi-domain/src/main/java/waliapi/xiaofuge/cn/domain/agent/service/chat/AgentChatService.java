package waliapi.xiaofuge.cn.domain.agent.service.chat;
import waliapi.xiaofuge.cn.domain.agent.service.IAgentArmoryService;
import waliapi.xiaofuge.cn.domain.agent.service.IAgentChatService;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import waliapi.xiaofuge.cn.domain.agent.adapter.port.IAgentRepository;
import waliapi.xiaofuge.cn.domain.agent.model.entity.AgentConfigEntity;
import waliapi.xiaofuge.cn.domain.channel.adapter.port.IChannelRepository;
import waliapi.xiaofuge.cn.domain.channel.model.entity.ApiKeyEntity;
import waliapi.xiaofuge.cn.domain.gateway.model.entity.ProxyRequestEntity;
import waliapi.xiaofuge.cn.domain.gateway.model.entity.ProxyResponseEntity;
import waliapi.xiaofuge.cn.domain.gateway.service.IGatewayService;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
@Component
public class AgentChatService implements IAgentChatService {

    private final IAgentArmoryService armoryService;
    private final IAgentRepository agentRepository;
    private final IChannelRepository channelRepository;
    private final IGatewayService gatewayService;
    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final ConcurrentHashMap<String, List<JSONObject>> sessionMessages = new ConcurrentHashMap<>();

    public AgentChatService(IAgentArmoryService armoryService,
                            IAgentRepository agentRepository,
                            IChannelRepository channelRepository,
                            IGatewayService gatewayService) {
        this.armoryService = armoryService;
        this.agentRepository = agentRepository;
        this.channelRepository = channelRepository;
        this.gatewayService = gatewayService;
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
     * 通过 IGatewayService 转发，走渠道分发、安全扫描、计费日志全链路。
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
        JSONObject requestBody = new JSONObject();
        requestBody.put("model", model);
        requestBody.put("messages", messages);
        requestBody.put("stream", false);

        try {
            // 获取可用 API key
            String apiKey = getAvailableApiKey();
            if (apiKey == null) {
                return "未找到可用的 API Key，请在管理后台创建 API Key。";
            }

            // 通过网关转发（走渠道分发 + 安全扫描 + 日志记录）
            Map<String, String> headers = new HashMap<>();
            headers.put("authorization", "Bearer " + apiKey);
            headers.put("content-type", "application/json");

            ProxyRequestEntity proxyRequest = ProxyRequestEntity.builder()
                    .model(model)
                    .body(requestBody)
                    .stream(false)
                    .apiKey(apiKey)
                    .protocolType("openai")
                    .headers(headers)
                    .build();

            ProxyResponseEntity proxyResponse = gatewayService.forward(proxyRequest);

            if (!proxyResponse.isSuccess()) {
                log.error("Agent chat gateway error: {}", proxyResponse.getErrorMessage());
                return "对话失败: " + proxyResponse.getErrorMessage();
            }

            if (proxyResponse.getBody() == null) {
                return "网关返回空响应";
            }

            JSONObject respJson = JSON.parseObject(proxyResponse.getBody());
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
     * 通过 IGatewayService 流式转发，走渠道分发 + 安全扫描 + 日志记录全链路。
     */
    public void handleMessageStream(String agentId, String sessionId, String userId,
                                     String message,
                                     Consumer<String> onChunk,
                                     Consumer<Throwable> onError,
                                     Runnable onComplete) {
        try {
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

            // 获取模型
            AgentConfigEntity config = agentRepository.getAgentByAgentId(agentId);
            String model = "agnes-2.0-flash";
            if (config != null && config.getConfigJson() != null) {
                JSONObject cfg = JSON.parseObject(config.getConfigJson());
                String cfgModel = cfg.getString("model");
                if (cfgModel != null && !cfgModel.isEmpty()) {
                    model = cfgModel;
                }
            }

            // 构造流式请求
            JSONObject requestBody = new JSONObject();
            requestBody.put("model", model);
            requestBody.put("messages", messages);
            requestBody.put("stream", true);

            String apiKey = getAvailableApiKey();
            if (apiKey == null) {
                onError.accept(new RuntimeException("未找到可用的 API Key"));
                return;
            }

            // 通过网关流式转发
            Map<String, String> headers = new HashMap<>();
            headers.put("authorization", "Bearer " + apiKey);
            headers.put("content-type", "application/json");

            ProxyRequestEntity proxyRequest = ProxyRequestEntity.builder()
                    .model(model)
                    .body(requestBody)
                    .stream(true)
                    .apiKey(apiKey)
                    .protocolType("openai")
                    .headers(headers)
                    .build();

            final StringBuilder fullContent = new StringBuilder();

            gatewayService.forwardStream(proxyRequest,
                    chunk -> {
                        // 解析 SSE chunk
                        if (chunk.startsWith("data: ")) {
                            chunk = chunk.substring(6).trim();
                        }
                        if ("[DONE]".equals(chunk)) {
                            return;
                        }
                        try {
                            JSONObject chunkJson = JSON.parseObject(chunk);
                            var choices = chunkJson.getJSONArray("choices");
                            if (choices != null && !choices.isEmpty()) {
                                var delta = choices.getJSONObject(0).getJSONObject("delta");
                                if (delta != null && delta.containsKey("content")) {
                                    String content = delta.getString("content");
                                    if (content != null) {
                                        fullContent.append(content);
                                        onChunk.accept(content);
                                    }
                                }
                            }
                        } catch (Exception e) {
                            log.warn("解析 SSE chunk 失败: {}", e.getMessage());
                        }
                    },
                    error -> {
                        log.error("Agent stream chat error: {}", error.getMessage(), error);
                        onError.accept(error);
                    },
                    () -> {
                        // 添加助手回复到历史
                        if (fullContent.length() > 0) {
                            JSONObject asstMsg = new JSONObject();
                            asstMsg.put("role", "assistant");
                            asstMsg.put("content", fullContent.toString());
                            messages.add(asstMsg);
                        }
                        onComplete.run();
                    }
            );
        } catch (Exception e) {
            log.error("Agent stream chat error: {}", e.getMessage(), e);
            onError.accept(e);
        }
    }
}
