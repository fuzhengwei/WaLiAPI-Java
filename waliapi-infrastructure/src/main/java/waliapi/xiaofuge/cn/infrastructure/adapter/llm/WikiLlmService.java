package waliapi.xiaofuge.cn.infrastructure.adapter.llm;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import waliapi.xiaofuge.cn.domain.gateway.model.entity.ProxyRequestEntity;
import waliapi.xiaofuge.cn.domain.gateway.model.entity.ProxyResponseEntity;
import waliapi.xiaofuge.cn.domain.gateway.service.IGatewayService;
import waliapi.xiaofuge.cn.domain.wiki.adapter.port.IWikiLlmService;

import java.util.*;

/**
 * Wiki LLM 服务实现
 * <p>
 * 通过 IGatewayService 代理调用 LLM，复用现有渠道路由逻辑
 *
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
@Component
public class WikiLlmService implements IWikiLlmService {

    private final IGatewayService gatewayService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public WikiLlmService(IGatewayService gatewayService) {
        this.gatewayService = gatewayService;
    }

    @Override
    public String chat(String model, String channelId, String systemPrompt, String userPrompt) {
        Map<String, Object> body = buildChatBody(model, systemPrompt, userPrompt, null);

        ProxyRequestEntity.ProxyRequestEntityBuilder reqBuilder = ProxyRequestEntity.builder()
                .model(model)
                .body(body)
                .stream(false);

        ProxyResponseEntity response = gatewayService.forward(reqBuilder.build());

        if (response.isSuccess() && response.getBody() != null) {
            return extractAnswer(response.getBody());
        }
        log.error("Wiki LLM 调用失败: model={}, error={}", model, response.getErrorMessage());
        return "";
    }

    @Override
    public Map<String, Object> chatWithUsage(String model, String channelId, String systemPrompt, String userPrompt) {
        Map<String, Object> body = buildChatBody(model, systemPrompt, userPrompt, null);

        ProxyRequestEntity.ProxyRequestEntityBuilder reqBuilder = ProxyRequestEntity.builder()
                .model(model)
                .body(body)
                .stream(false);

        ProxyResponseEntity response = gatewayService.forward(reqBuilder.build());

        Map<String, Object> result = new HashMap<>();
        if (response.isSuccess() && response.getBody() != null) {
            result.put("answer", extractAnswer(response.getBody()));
            Map<String, Object> usage = new HashMap<>();
            usage.put("prompt_tokens", response.getPromptTokens());
            usage.put("completion_tokens", response.getCompletionTokens());
            usage.put("total_tokens", response.getTotalTokens());
            result.put("usage", usage);
        } else {
            result.put("answer", "抱歉，回答生成失败: " +
                    (response.getErrorMessage() != null ? response.getErrorMessage() : "未知错误"));
            result.put("usage", Map.of());
        }
        return result;
    }

    private Map<String, Object> buildChatBody(String model, String systemPrompt, String userPrompt,
                                               List<Map<String, String>> history) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("stream", false);
        body.put("temperature", 0.3);

        List<Map<String, String>> messages = new ArrayList<>();
        if (systemPrompt != null && !systemPrompt.isEmpty()) {
            messages.add(Map.of("role", "system", "content", systemPrompt));
        }
        if (history != null) {
            for (Map<String, String> msg : history) {
                messages.add(msg);
            }
        }
        messages.add(Map.of("role", "user", "content", userPrompt));
        body.put("messages", messages);

        return body;
    }

    /**
     * 从 OpenAI 格式响应中提取回答文本
     */
    private String extractAnswer(String responseBody) {
        try {
            Map<String, Object> parsed = objectMapper.readValue(responseBody,
                    new TypeReference<Map<String, Object>>() {});
            Object choicesObj = parsed.get("choices");
            if (choicesObj instanceof List<?> choices && !choices.isEmpty()) {
                Object first = choices.get(0);
                if (first instanceof Map<?, ?> choice) {
                    Object message = choice.get("message");
                    if (message instanceof Map<?, ?> msg) {
                        Object content = msg.get("content");
                        if (content != null) {
                            return content.toString();
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.error("解析 LLM 响应失败: {}", e.getMessage());
        }
        return "";
    }
}
