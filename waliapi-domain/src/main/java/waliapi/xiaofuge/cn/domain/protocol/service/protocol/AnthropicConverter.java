package waliapi.xiaofuge.cn.domain.protocol.service.protocol;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Anthropic Messages ↔ OpenAI Chat Completions 双向转换器
 * <p>
 * 完整移植自 Rust 版 protocol/mod.rs 中 anthropic_to_openai 和 openai_to_anthropic 函数。
 */
public class AnthropicConverter {

    /**
     * 将 Anthropic Messages 请求转为 OpenAI Chat Completions 格式
     * <p>
     * 转换逻辑：
     * 1. system 字段 (string 或 array) → 提取为 system message 放到 messages 开头
     * 2. messages 中 content 如果是 array，解析 text/tool_use/tool_result/thinking blocks
     * 3. tool_use → assistant message with tool_calls
     * 4. tool_result → tool message
     * 5. thinking → 提取文本
     * 6. max_tokens 直接传递
     * 7. stop_sequences → stop
     * 8. tools: Anthropic {name, description, input_schema} → OpenAI {type: function, function: {name, description, parameters}}
     * 9. tool_choice: {type: auto/any/tool} → "auto"/"required"/{type: function, function: {name}}
     * 10. type "custom" 或无 type → function tool; 其他 type (web_search 等) → 跳过
     *
     * @param body Anthropic Messages 请求体 JSON 字符串
     * @return OpenAI Chat Completions 请求体 JSON 字符串
     */
    public static String anthropicToOpenai(String body) {
        JSONObject anthropicBody = JSON.parseObject(body);

        String model = anthropicBody.getString("model");
        if (model == null) {
            model = "";
        }

        Object messagesObj = anthropicBody.get("messages");
        JSONArray messages = messagesObj instanceof JSONArray ? (JSONArray) messagesObj : new JSONArray();

        Long maxTokensVal = anthropicBody.getLong("max_tokens");
        long maxTokens = maxTokensVal != null ? maxTokensVal : 4096L;
        Boolean streamVal = anthropicBody.getBoolean("stream");
        boolean stream = streamVal != null ? streamVal : false;

        // Extract system message and prepend it
        String system = extractSystem(anthropicBody);

        // Convert Anthropic message content (array format) to OpenAI string format
        JSONArray openaiMessages = convertAnthropicMessagesToOpenai(messages, system);

        JSONObject openaiBody = new JSONObject();
        openaiBody.put("model", model);
        openaiBody.put("messages", openaiMessages);
        openaiBody.put("max_tokens", maxTokens);
        openaiBody.put("stream", stream);

        // Pass through temperature
        if (anthropicBody.containsKey("temperature")) {
            openaiBody.put("temperature", anthropicBody.get("temperature"));
        }
        // Pass through top_p
        if (anthropicBody.containsKey("top_p")) {
            openaiBody.put("top_p", anthropicBody.get("top_p"));
        }
        // Pass through top_k
        if (anthropicBody.containsKey("top_k")) {
            openaiBody.put("top_k", anthropicBody.get("top_k"));
        }
        // stop_sequences → stop
        if (anthropicBody.containsKey("stop_sequences")) {
            openaiBody.put("stop", anthropicBody.get("stop_sequences"));
        }
        // Note: thinking field is not forwarded to OpenAI API since most providers don't support it.

        // Convert Anthropic tools to OpenAI tools format
        convertAnthropicTools(anthropicBody, openaiBody);

        // Convert tool_choice
        convertAnthropicToolChoice(anthropicBody, openaiBody);

        return openaiBody.toJSONString();
    }

    /**
     * 将 OpenAI Chat Completions 响应转回 Anthropic Messages 格式
     * <p>
     * 转换逻辑：
     * 1. choices[0].message.content → text content block
     * 2. choices[0].message.tool_calls → tool_use content blocks
     * 3. finish_reason: stop→end_turn, length→max_tokens, tool_calls→tool_use
     * 4. usage: prompt_tokens→input_tokens, completion_tokens→output_tokens
     *
     * @param openaiResponse OpenAI Chat Completions 响应体 JSON 字符串
     * @param model          模型名称
     * @return Anthropic Messages 响应体 JSON 字符串
     */
    public static String openaiToAnthropic(String openaiResponse, String model) {
        JSONObject openaiResp = JSON.parseObject(openaiResponse);

        JSONArray choices = openaiResp.getJSONArray("choices");
        JSONObject choice = (choices != null && !choices.isEmpty()) ? choices.getJSONObject(0) : null;

        JSONObject message = choice != null ? choice.getJSONObject("message") : null;

        String contentText = message != null ? message.getString("content") : "";
        if (contentText == null) {
            contentText = "";
        }

        String finishReason = choice != null ? choice.getString("finish_reason") : "stop";
        if (finishReason == null) {
            finishReason = "stop";
        }

        String stopReason;
        switch (finishReason) {
            case "stop":
                stopReason = "end_turn";
                break;
            case "length":
                stopReason = "max_tokens";
                break;
            case "tool_calls":
                stopReason = "tool_use";
                break;
            default:
                stopReason = "end_turn";
                break;
        }

        JSONObject usage = openaiResp.getJSONObject("usage");
        long inputTokens = usage != null ? usage.getLongValue("prompt_tokens") : 0L;
        long outputTokens = usage != null ? usage.getLongValue("completion_tokens") : 0L;

        // Build content array: text blocks + tool_use blocks
        JSONArray contentBlocks = new JSONArray();

        // Add text block if present
        if (!contentText.isEmpty()) {
            JSONObject textBlock = new JSONObject();
            textBlock.put("type", "text");
            textBlock.put("text", contentText);
            contentBlocks.add(textBlock);
        }

        // Add tool_use blocks for tool_calls
        JSONArray toolCalls = message != null ? message.getJSONArray("tool_calls") : null;
        if (toolCalls != null) {
            for (int i = 0; i < toolCalls.size(); i++) {
                JSONObject tc = toolCalls.getJSONObject(i);
                String id = tc.getString("id");
                if (id == null) {
                    id = "";
                }
                JSONObject func = tc.getJSONObject("function");
                String name = func != null ? func.getString("name") : "";
                if (name == null) {
                    name = "";
                }
                String argumentsStr = func != null ? func.getString("arguments") : "{}";
                if (argumentsStr == null || argumentsStr.isEmpty()) {
                    argumentsStr = "{}";
                }

                Object input;
                try {
                    input = JSON.parse(argumentsStr);
                } catch (Exception e) {
                    input = new JSONObject();
                }

                JSONObject toolUseBlock = new JSONObject();
                toolUseBlock.put("type", "tool_use");
                toolUseBlock.put("id", id);
                toolUseBlock.put("name", name);
                toolUseBlock.put("input", input);
                contentBlocks.add(toolUseBlock);
            }
        }

        // If no content blocks at all, add empty text
        if (contentBlocks.isEmpty()) {
            JSONObject emptyText = new JSONObject();
            emptyText.put("type", "text");
            emptyText.put("text", "");
            contentBlocks.add(emptyText);
        }

        // Build response
        String id = openaiResp.getString("id");
        if (id == null || id.isEmpty()) {
            id = "msg_" + UUID.randomUUID().toString().replace("-", "");
        }

        JSONObject response = new JSONObject();
        response.put("id", id);
        response.put("type", "message");
        response.put("role", "assistant");
        response.put("model", model);
        response.put("content", contentBlocks);
        response.put("stop_reason", stopReason);

        JSONObject usageObj = new JSONObject();
        usageObj.put("input_tokens", inputTokens);
        usageObj.put("output_tokens", outputTokens);
        response.put("usage", usageObj);

        return response.toJSONString();
    }

    // ==================== Private Helper Methods ====================

    /**
     * 提取 system 字段（支持 string 或 array 格式）
     */
    private static String extractSystem(JSONObject anthropicBody) {
        if (!anthropicBody.containsKey("system")) {
            return null;
        }
        Object systemObj = anthropicBody.get("system");
        if (systemObj instanceof String) {
            String s = (String) systemObj;
            return s.isEmpty() ? null : s;
        }
        if (systemObj instanceof JSONArray) {
            JSONArray arr = (JSONArray) systemObj;
            List<String> texts = new ArrayList<>();
            for (int i = 0; i < arr.size(); i++) {
                JSONObject block = arr.getJSONObject(i);
                if (block != null) {
                    String text = block.getString("text");
                    if (text != null) {
                        texts.add(text);
                    }
                }
            }
            String joined = String.join("", texts);
            return joined.isEmpty() ? null : joined;
        }
        return null;
    }

    /**
     * 将 Anthropic messages 数组转为 OpenAI messages 数组
     * 处理 text, tool_use (assistant), tool_result (user), thinking, image 等 content block 类型
     */
    private static JSONArray convertAnthropicMessagesToOpenai(JSONArray messages, String system) {
        JSONArray msgs = new JSONArray();

        // Prepend system message if present
        if (system != null && !system.isEmpty()) {
            JSONObject sysMsg = new JSONObject();
            sysMsg.put("role", "system");
            sysMsg.put("content", system);
            msgs.add(sysMsg);
        }

        if (messages == null) {
            return msgs;
        }

        for (int i = 0; i < messages.size(); i++) {
            JSONObject msg = messages.getJSONObject(i);
            if (msg == null) {
                continue;
            }
            String role = msg.getString("role");
            if (role == null || role.isEmpty()) {
                role = "user";
            }

            Object contentObj = msg.get("content");

            if (contentObj instanceof JSONArray) {
                // Complex content: may contain text, tool_use, tool_result, thinking, image blocks
                JSONArray contentArr = (JSONArray) contentObj;
                List<String> textParts = new ArrayList<>();
                List<JSONObject> toolCalls = new ArrayList<>();
                List<JSONObject> toolResults = new ArrayList<>();

                for (int j = 0; j < contentArr.size(); j++) {
                    JSONObject block = contentArr.getJSONObject(j);
                    if (block == null) {
                        continue;
                    }
                    String blockType = block.getString("type");
                    if (blockType == null) {
                        blockType = "";
                    }

                    switch (blockType) {
                        case "text": {
                            String t = block.getString("text");
                            if (t != null) {
                                textParts.add(t);
                            }
                            break;
                        }
                        case "tool_use": {
                            // Anthropic tool_use → OpenAI assistant tool_calls
                            String id = block.getString("id");
                            if (id == null) {
                                id = "";
                            }
                            String name = block.getString("name");
                            if (name == null) {
                                name = "";
                            }
                            Object input = block.get("input");
                            if (input == null) {
                                input = new JSONObject();
                            }
                            String arguments = JSON.toJSONString(input);

                            JSONObject toolCall = new JSONObject();
                            toolCall.put("id", id);
                            toolCall.put("type", "function");
                            JSONObject funcObj = new JSONObject();
                            funcObj.put("name", name);
                            funcObj.put("arguments", arguments);
                            toolCall.put("function", funcObj);
                            toolCalls.add(toolCall);
                            break;
                        }
                        case "thinking": {
                            // Anthropic thinking block — extract text, include as text
                            String t = block.getString("thinking");
                            if (t != null) {
                                textParts.add(t);
                            }
                            break;
                        }
                        case "image": {
                            // Anthropic image block — skip for now
                            // Future: convert to OpenAI image_url format
                            break;
                        }
                        case "tool_result": {
                            // Anthropic tool_result → OpenAI tool message
                            String toolUseId = block.getString("tool_use_id");
                            if (toolUseId == null) {
                                toolUseId = "";
                            }
                            Object resultContentObj = block.get("content");
                            String resultContent;
                            if (resultContentObj instanceof JSONArray) {
                                JSONArray rc = (JSONArray) resultContentObj;
                                List<String> texts = new ArrayList<>();
                                for (int k = 0; k < rc.size(); k++) {
                                    JSONObject b = rc.getJSONObject(k);
                                    if (b != null) {
                                        String t = b.getString("text");
                                        if (t != null) {
                                            texts.add(t);
                                        }
                                    }
                                }
                                resultContent = String.join("", texts);
                            } else if (resultContentObj instanceof String) {
                                resultContent = (String) resultContentObj;
                            } else {
                                resultContent = "";
                            }

                            JSONObject toolResult = new JSONObject();
                            toolResult.put("role", "tool");
                            toolResult.put("tool_call_id", toolUseId);
                            toolResult.put("content", resultContent);
                            toolResults.add(toolResult);
                            break;
                        }
                        default:
                            // Unknown block type — skip
                            break;
                    }
                }

                if (!toolCalls.isEmpty()) {
                    // Assistant message with tool_calls
                    Object content = textParts.isEmpty() ? null : String.join("", textParts);
                    JSONObject assistantMsg = new JSONObject();
                    assistantMsg.put("role", role);
                    assistantMsg.put("content", content);
                    assistantMsg.put("tool_calls", new JSONArray(toolCalls));
                    msgs.add(assistantMsg);
                } else if (!toolResults.isEmpty()) {
                    // Tool result messages (may be multiple)
                    // If there's also text, add it as a preceding user message
                    if (!textParts.isEmpty()) {
                        JSONObject textMsg = new JSONObject();
                        textMsg.put("role", role);
                        textMsg.put("content", String.join("", textParts));
                        msgs.add(textMsg);
                    }
                    for (JSONObject tr : toolResults) {
                        msgs.add(tr);
                    }
                } else {
                    // Plain text message
                    JSONObject textMsg = new JSONObject();
                    textMsg.put("role", role);
                    textMsg.put("content", String.join("", textParts));
                    msgs.add(textMsg);
                }
            } else if (contentObj instanceof String) {
                // Simple string content
                JSONObject simpleMsg = new JSONObject();
                simpleMsg.put("role", role);
                simpleMsg.put("content", contentObj);
                msgs.add(simpleMsg);
            } else {
                // Fallback: pass content as-is
                JSONObject fallbackMsg = new JSONObject();
                fallbackMsg.put("role", role);
                fallbackMsg.put("content", contentObj != null ? contentObj : "");
                msgs.add(fallbackMsg);
            }
        }

        return msgs;
    }

    /**
     * 转换 Anthropic tools 为 OpenAI tools 格式
     * Anthropic: {"name": "xxx", "description": "xxx", "input_schema": {...}}
     * OpenAI: {"type": "function", "function": {"name": "xxx", "description": "xxx", "parameters": {...}}}
     * type "custom" 或无 type → function tool; 其他 type (web_search 等) → 跳过
     */
    private static void convertAnthropicTools(JSONObject anthropicBody, JSONObject openaiBody) {
        JSONArray tools = anthropicBody.getJSONArray("tools");
        if (tools == null) {
            return;
        }

        JSONArray openaiTools = new JSONArray();
        for (int i = 0; i < tools.size(); i++) {
            JSONObject tool = tools.getJSONObject(i);
            if (tool == null) {
                continue;
            }
            // Get the tool type — Anthropic custom tools use "custom" or have no type field
            String toolType = tool.getString("type");
            if (toolType == null) {
                toolType = "custom";
            }

            switch (toolType) {
                case "custom":
                case "": {
                    // Standard function tools
                    String name = tool.getString("name");
                    if (name == null || name.isEmpty()) {
                        continue;
                    }
                    String description = tool.getString("description");
                    if (description == null) {
                        description = "";
                    }
                    Object parameters = tool.get("input_schema");
                    if (parameters == null) {
                        parameters = new JSONObject();
                    }

                    JSONObject openaiTool = new JSONObject();
                    openaiTool.put("type", "function");
                    JSONObject funcObj = new JSONObject();
                    funcObj.put("name", name);
                    funcObj.put("description", description);
                    funcObj.put("parameters", parameters);
                    openaiTool.put("function", funcObj);
                    openaiTools.add(openaiTool);
                    break;
                }
                default:
                    // Built-in tools (web_search_*, computer_*, bash_*, text_editor_*, etc.) — skip
                    break;
            }
        }

        if (!openaiTools.isEmpty()) {
            openaiBody.put("tools", openaiTools);
        }
    }

    /**
     * 转换 Anthropic tool_choice 为 OpenAI tool_choice
     * Anthropic: {"type": "auto"} or {"type": "any"} or {"type": "tool", "name": "xxx"}
     * OpenAI: "auto" or "required" or {"type": "function", "function": {"name": "xxx"}}
     */
    private static void convertAnthropicToolChoice(JSONObject anthropicBody, JSONObject openaiBody) {
        if (!anthropicBody.containsKey("tool_choice")) {
            return;
        }
        Object tcObj = anthropicBody.get("tool_choice");
        if (!(tcObj instanceof JSONObject)) {
            if (tcObj instanceof String) {
                openaiBody.put("tool_choice", tcObj);
            }
            return;
        }

        JSONObject tc = (JSONObject) tcObj;
        String tcType = tc.getString("type");
        if (tcType == null) {
            return;
        }

        Object openaiTc;
        switch (tcType) {
            case "auto":
                openaiTc = "auto";
                break;
            case "any":
                openaiTc = "required";
                break;
            case "tool": {
                String name = tc.getString("name");
                if (name == null) {
                    name = "";
                }
                JSONObject toolChoiceObj = new JSONObject();
                toolChoiceObj.put("type", "function");
                JSONObject funcObj = new JSONObject();
                funcObj.put("name", name);
                toolChoiceObj.put("function", funcObj);
                openaiTc = toolChoiceObj;
                break;
            }
            default:
                openaiTc = "auto";
                break;
        }

        openaiBody.put("tool_choice", openaiTc);
    }
}
