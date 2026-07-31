package waliapi.xiaofuge.cn.domain.protocol.service.protocol;

import waliapi.xiaofuge.cn.domain.protocol.model.valobj.ProtocolFormatVO;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;

import java.util.Map;

/**
 * 协议检测器
 * 根据请求头和请求体判断协议格式：OpenAI / Anthropic / Responses API
 */
public class ProtocolDetector {

    /**
     * 检测请求的协议格式
     *
     * @param headers 请求头（key 小写）
     * @param body    请求体 JSON 字符串
     * @return 协议格式枚举
     */
    public static ProtocolFormatVO detect(Map<String, String> headers, String body) {
        // Check for anthropic-version header
        if (headers != null && headers.containsKey("anthropic-version")) {
            return ProtocolFormatVO.ANTHROPIC;
        }
        // Check for x-api-key without Authorization
        if (headers != null && headers.containsKey("x-api-key") && !headers.containsKey("authorization")) {
            return ProtocolFormatVO.ANTHROPIC;
        }
        // Check body: Responses API uses "input" instead of "messages"
        try {
            JSONObject json = JSON.parseObject(body);
            if (json.containsKey("input") && !json.containsKey("messages")) {
                return ProtocolFormatVO.RESPONSES;
            }
        } catch (Exception ignored) {
        }

        return ProtocolFormatVO.OPENAI;
    }

    /**
     * 从请求头中提取 API Key
     * 优先从 Authorization: Bearer xxx 中提取，其次从 x-api-key 中提取
     *
     * @param headers 请求头（key 小写）
     * @return API Key，如果找不到返回 null
     */
    public static String extractApiKey(Map<String, String> headers) {
        if (headers == null) {
            return null;
        }
        // Try Authorization: Bearer ***
        String auth = headers.get("authorization");
        if (auth != null && auth.startsWith("Bearer ")) {
            String key = auth.substring(7).trim();
            if (!key.isEmpty()) {
                return key;
            }
        }
        // Fall back to x-api-key
        String apiKey = headers.get("x-api-key");
        if (apiKey != null && !apiKey.trim().isEmpty()) {
            return apiKey.trim();
        }
        return null;
    }
}
