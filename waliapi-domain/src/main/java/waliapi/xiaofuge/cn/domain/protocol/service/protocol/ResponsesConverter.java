package waliapi.xiaofuge.cn.domain.protocol.service.protocol;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Responses API ↔ OpenAI Chat Completions 双向转换器
 * <p>
 * 完整移植自 Rust 版 protocol/mod.rs 中 responses_to_openai 和 openai_to_responses 函数。
 */
public class ResponsesConverter {

    /**
     * 将 Responses API 请求转为 OpenAI Chat Completions 格式
     * <p>
     * 转换逻辑：
     * 1. input array → messages array
     * 2. input item types: message → standard chat message; function_call → assistant with tool_calls;
     *    function_call_output → tool message; simple text/string → user message
     * 3. max_output_tokens → max_tokens
     * 4. instructions → system message prepend
     * 5. tools: Responses flat format {type: function, name, parameters, description} →
     *    OpenAI nested format {type: function, function: {name, parameters, description}}; 已有 function 字段的 pass through; 非 function 类型跳过
     * 6. tool_choice 直接传递
     * 7. temperature, top_p 直接传递
     *
     * @param body Responses API 请求体 JSON 字符串
     * @return OpenAI Chat Completions 请求体 JSON 字符串
     */
    public static String responsesToOpenai(String body) {
        JSONObject responsesBody = JSON.parseObject(body);

        String model = responsesBody.getString("model");
        if (model == null) {
            model = "";
        }

        // Convert input array to messages array
        JSONArray messages;
        Object inputObj = responsesBody.get("input");
        if (inputObj != null) {
            messages = convertResponsesInputToMessages(inputObj);
        } else {
            messages = new JSONArray();
        }

        // max_output_tokens → max_tokens
        Long maxTokensVal = responsesBody.getLong("max_output_tokens");
        long maxTokens = maxTokensVal != null ? maxTokensVal : 4096L;
        Boolean streamVal = responsesBody.getBoolean("stream");
        boolean stream = streamVal != null ? streamVal : false;

        JSONObject openaiBody = new JSONObject();
        openaiBody.put("model", model);
        openaiBody.put("messages", messages);
        openaiBody.put("max_tokens", maxTokens);
        openaiBody.put("stream", stream);

        // Pass through temperature
        if (responsesBody.containsKey("temperature")) {
            openaiBody.put("temperature", responsesBody.get("temperature"));
        }
        // Pass through top_p
        if (responsesBody.containsKey("top_p")) {
            openaiBody.put("top_p", responsesBody.get("top_p"));
        }

        // Convert Responses API tools to Chat Completions tools format
        convertResponsesTools(responsesBody, openaiBody);

        // Pass through tool_choice (format is the same between Responses and Chat Completions)
        if (responsesBody.containsKey("tool_choice")) {
            openaiBody.put("tool_choice", responsesBody.get("tool_choice"));
        }

        // Pass through instructions as a system message if present
        String instructions = responsesBody.getString("instructions");
        if (instructions != null && !instructions.isEmpty()) {
            JSONArray msgs = openaiBody.getJSONArray("messages");
            if (msgs != null) {
                JSONObject sysMsg = new JSONObject();
                sysMsg.put("role", "system");
                sysMsg.put("content", instructions);
                msgs.add(0, sysMsg);
            }
        }

        return openaiBody.toJSONString();
    }

    /**
     * 将 OpenAI Chat Completions 响应转为 Responses API 格式
     * <p>
     * 转换逻辑：
     * 1. choices[0].message.content → message output with output_text content block
     * 2. choices[0].message.tool_calls → function_call output items
     * 3. finish_reason 直接传递
     * 4. usage: prompt_tokens→input_tokens, completion_tokens→output_tokens
     * 5. 生成 id (如果不存在用 "resp_" + UUID)
     *
     * @param openaiResponse OpenAI Chat Completions 响应体 JSON 字符串
     * @param model          模型名称
     * @return Responses API 响应体 JSON 字符串
     */
    public static String openaiToResponses(String openaiResponse, String model) {
        JSONObject openaiResp = JSON.parseObject(openaiResponse);

        JSONArray choices = openaiResp.getJSONArray("choices");
        JSONObject choice = (choices != null && !choices.isEmpty()) ? choices.getJSONObject(0) : null;

        JSONObject message = choice != null ? choice.getJSONObject("message") : null;

        String content = message != null ? message.getString("content") : "";
        if (content == null) {
            content = "";
        }

        String finishReason = choice != null ? choice.getString("finish_reason") : "stop";
        if (finishReason == null) {
            finishReason = "stop";
        }

        JSONObject usage = openaiResp.getJSONObject("usage");
        long promptTokens = usage != null ? usage.getLongValue("prompt_tokens") : 0L;
        long completionTokens = usage != null ? usage.getLongValue("completion_tokens") : 0L;

        // Build output array: message + function_call items
        JSONArray output = new JSONArray();

        // Add function_call outputs for tool_calls
        JSONArray toolCalls = message != null ? message.getJSONArray("tool_calls") : null;
        if (toolCalls != null) {
            for (int i = 0; i < toolCalls.size(); i++) {
                JSONObject tc = toolCalls.getJSONObject(i);
                JSONObject func = tc.getJSONObject("function");
                String name = func != null ? func.getString("name") : "";
                if (name == null) {
                    name = "";
                }
                String arguments = func != null ? func.getString("arguments") : "";
                if (arguments == null) {
                    arguments = "";
                }
                String callId = tc.getString("id");
                if (callId == null) {
                    callId = "";
                }

                JSONObject fcItem = new JSONObject();
                fcItem.put("id", "fc_" + UUID.randomUUID().toString().replace("-", ""));
                fcItem.put("type", "function_call");
                fcItem.put("call_id", callId);
                fcItem.put("name", name);
                fcItem.put("arguments", arguments);
                fcItem.put("status", "completed");
                output.add(fcItem);
            }
        }

        // Add text message output (always include, even if empty when tool_calls present)
        if (!content.isEmpty() || output.isEmpty()) {
            JSONObject msgItem = new JSONObject();
            msgItem.put("id", "msg_" + UUID.randomUUID().toString().replace("-", ""));
            msgItem.put("type", "message");
            msgItem.put("role", "assistant");

            JSONArray msgContent = new JSONArray();
            JSONObject textBlock = new JSONObject();
            textBlock.put("type", "output_text");
            textBlock.put("text", content);
            msgContent.add(textBlock);
            msgItem.put("content", msgContent);
            msgItem.put("status", "completed");
            output.add(msgItem);
        }

        // Generate id if not present
        String id = openaiResp.getString("id");
        if (id == null || id.isEmpty()) {
            id = "resp_" + UUID.randomUUID().toString();
        }

        JSONObject response = new JSONObject();
        response.put("id", id);
        response.put("object", "response");
        response.put("created_at", System.currentTimeMillis() / 1000);
        response.put("model", model);
        response.put("output", output);

        JSONObject usageObj = new JSONObject();
        usageObj.put("input_tokens", promptTokens);
        usageObj.put("output_tokens", completionTokens);
        usageObj.put("total_tokens", promptTokens + completionTokens);
        response.put("usage", usageObj);

        response.put("status", "completed");
        response.put("finish_reason", finishReason);

        return response.toJSONString();
    }

    // ==================== Private Helper Methods ====================

    /**
     * 将 Responses API input 转为 OpenAI messages 数组
     * 处理类型: message, function_call (assistant tool call), function_call_output (tool result),
     * simple text/string, raw string
     */
    private static JSONArray convertResponsesInputToMessages(Object inputObj) {
        JSONArray msgs = new JSONArray();

        if (inputObj instanceof JSONArray) {
            JSONArray arr = (JSONArray) inputObj;
            for (int i = 0; i < arr.size(); i++) {
                Object itemObj = arr.get(i);
                if (!(itemObj instanceof JSONObject)) {
                    // Raw string input
                    if (itemObj instanceof String) {
                        JSONObject msg = new JSONObject();
                        msg.put("role", "user");
                        msg.put("content", itemObj);
                        msgs.add(msg);
                    }
                    continue;
                }

                JSONObject item = (JSONObject) itemObj;
                String itemType = item.getString("type");
                if (itemType == null) {
                    itemType = "";
                }

                switch (itemType) {
                    case "function_call": {
                        // function_call: assistant's tool call → OpenAI assistant message with tool_calls
                        String name = item.getString("name");
                        if (name == null) {
                            name = "";
                        }
                        String arguments = item.getString("arguments");
                        if (arguments == null) {
                            arguments = "";
                        }
                        String callId = item.getString("call_id");
                        if (callId == null) {
                            callId = "";
                        }

                        JSONObject msg = new JSONObject();
                        msg.put("role", "assistant");
                        msg.put("content", null);

                        JSONArray toolCalls = new JSONArray();
                        JSONObject toolCall = new JSONObject();
                        toolCall.put("id", callId);
                        toolCall.put("type", "function");
                        JSONObject funcObj = new JSONObject();
                        funcObj.put("name", name);
                        funcObj.put("arguments", arguments);
                        toolCall.put("function", funcObj);
                        toolCalls.add(toolCall);
                        msg.put("tool_calls", toolCalls);
                        msgs.add(msg);
                        break;
                    }

                    case "function_call_output": {
                        // function_call_output: tool result → OpenAI tool message
                        String callId = item.getString("call_id");
                        if (callId == null) {
                            callId = "";
                        }
                        String output = item.getString("output");
                        if (output == null) {
                            output = "";
                        }

                        JSONObject msg = new JSONObject();
                        msg.put("role", "tool");
                        msg.put("tool_call_id", callId);
                        msg.put("content", output);
                        msgs.add(msg);
                        break;
                    }

                    case "message":
                    default: {
                        // message: standard chat message (also handles items with role but unknown type)
                        if (item.containsKey("role")) {
                            String role = item.getString("role");
                            if (role == null || role.isEmpty()) {
                                role = "user";
                            }

                            Object contentField = item.get("content");
                            Object content;
                            if (contentField instanceof JSONArray) {
                                JSONArray contentArr = (JSONArray) contentField;
                                List<String> texts = new ArrayList<>();
                                for (int j = 0; j < contentArr.size(); j++) {
                                    JSONObject block = contentArr.getJSONObject(j);
                                    if (block != null) {
                                        // input_text, output_text, text
                                        String text = block.getString("text");
                                        if (text != null) {
                                            texts.add(text);
                                        }
                                    }
                                }
                                content = String.join("", texts);
                            } else if (contentField instanceof String) {
                                content = contentField;
                            } else {
                                content = "";
                            }

                            JSONObject msg = new JSONObject();
                            msg.put("role", role);
                            msg.put("content", content);
                            msgs.add(msg);
                        } else if (item.containsKey("text")) {
                            // Simple text item
                            String text = item.getString("text");
                            if (text == null) {
                                text = "";
                            }
                            JSONObject msg = new JSONObject();
                            msg.put("role", "user");
                            msg.put("content", text);
                            msgs.add(msg);
                        }
                        // else: unknown item type without role or text — skip
                        break;
                    }
                }
            }
        } else if (inputObj instanceof String) {
            // Simple string input
            JSONObject msg = new JSONObject();
            msg.put("role", "user");
            msg.put("content", inputObj);
            msgs.add(msg);
        }

        return msgs;
    }

    /**
     * 转换 Responses API tools 为 OpenAI Chat Completions tools 格式
     * Responses API uses flat format: { type: "function", name, parameters, description }
     * Chat Completions uses nested format: { type: "function", function: { name, parameters, description } }
     * 已有 function 字段的 pass through; 非 function 类型跳过
     */
    private static void convertResponsesTools(JSONObject responsesBody, JSONObject openaiBody) {
        JSONArray tools = responsesBody.getJSONArray("tools");
        if (tools == null) {
            return;
        }

        JSONArray openaiTools = new JSONArray();
        for (int i = 0; i < tools.size(); i++) {
            JSONObject tool = tools.getJSONObject(i);
            if (tool == null) {
                continue;
            }
            String toolType = tool.getString("type");
            if (toolType == null) {
                toolType = "";
            }

            if ("function".equals(toolType)) {
                // Already in Chat Completions format (has "function" field) — pass through
                if (tool.containsKey("function")) {
                    openaiTools.add(tool);
                    continue;
                }

                // Responses API flat format → convert to Chat Completions nested format
                JSONObject funcObj = new JSONObject();
                funcObj.put("name", tool.getOrDefault("name", null));
                funcObj.put("parameters", tool.getOrDefault("parameters", null));

                if (tool.containsKey("description")) {
                    funcObj.put("description", tool.get("description"));
                }
                if (tool.containsKey("strict")) {
                    funcObj.put("strict", tool.get("strict"));
                }

                JSONObject openaiTool = new JSONObject();
                openaiTool.put("type", "function");
                openaiTool.put("function", funcObj);
                openaiTools.add(openaiTool);
            }
            // Built-in tools (web_search, file_search, computer_use, etc.) — skip
        }

        if (!openaiTools.isEmpty()) {
            openaiBody.put("tools", openaiTools);
        }
    }
}
