package waliapi.xiaofuge.cn.domain.agent.service;

import java.util.function.Consumer;

/**
 * Agent 对话服务接口
 */
public interface IAgentChatService {
    String createSession(String agentId, String userId);
    String handleMessage(String agentId, String sessionId, String userId, String message);
    void handleMessageStream(String agentId, String sessionId, String userId,
                             String message,
                             Consumer<String> onChunk,
                             Consumer<Throwable> onError,
                             Runnable onComplete);
}
