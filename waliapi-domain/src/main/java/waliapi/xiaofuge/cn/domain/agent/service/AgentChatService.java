package waliapi.xiaofuge.cn.domain.agent.service;

import org.springframework.stereotype.Component;

import com.google.adk.runner.InMemoryRunner;
import com.google.adk.events.Event;
import com.google.adk.sessions.Session;
import com.google.genai.types.Content;
import com.google.genai.types.Part;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.functions.Consumer;
import lombok.extern.slf4j.Slf4j;
import waliapi.xiaofuge.cn.domain.agent.model.entity.AgentRegisterEntity;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class AgentChatService {

    private final AgentArmoryService armoryService;
    private final ConcurrentHashMap<String, Session> sessionCache = new ConcurrentHashMap<>();

    public AgentChatService(AgentArmoryService armoryService) {
        this.armoryService = armoryService;
    }

    /**
     * Create a new session for an agent.
     */
    public String createSession(String agentId, String userId) {
        AgentRegisterEntity register = armoryService.getRegistered(agentId);
        InMemoryRunner runner = register.getRunner();

        Session session = runner.sessionService()
                .createSession(register.getAppName(), userId)
                .blockingGet();

        String sessionId = session.id();
        sessionCache.put(sessionId, session);
        log.info("Created session {} for agent {}", sessionId, agentId);
        return sessionId;
    }

    /**
     * Send a message and get synchronous response.
     */
    public String handleMessage(String agentId, String sessionId, String userId, String message) {
        AgentRegisterEntity register = armoryService.getRegistered(agentId);
        InMemoryRunner runner = register.getRunner();

        Session session = sessionCache.get(sessionId);
        if (session == null) {
            session = runner.sessionService()
                    .getSession(register.getAppName(), sessionId, userId, Optional.empty())
                    .blockingGet();
            if (session != null) {
                sessionCache.put(sessionId, session);
            }
        }

        Content content = Content.fromParts(Part.fromText(message));

        Flowable<Event> events = runner.runAsync(sessionId, userId, content);

        StringBuilder response = new StringBuilder();
        events.blockingForEach(event -> {
            if (event.content() != null && event.content().isPresent()) {
                Content eventContent = event.content().get();
                if (eventContent.parts() != null && eventContent.parts().isPresent()) {
                    for (Part part : eventContent.parts().get()) {
                        if (part.text() != null && part.text().isPresent()) {
                            response.append(part.text().get());
                        }
                    }
                }
            }
        });

        return response.toString();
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
            AgentRegisterEntity register = armoryService.getRegistered(agentId);
            InMemoryRunner runner = register.getRunner();

            Session session = sessionCache.get(sessionId);
            if (session == null) {
                session = runner.sessionService()
                        .getSession(register.getAppName(), sessionId, userId, Optional.empty())
                        .blockingGet();
                if (session != null) {
                    sessionCache.put(sessionId, session);
                }
            }

            Content content = Content.fromParts(Part.fromText(message));
            Flowable<Event> events = runner.runAsync(sessionId, userId, content);

            events.subscribe(
                    event -> {
                        if (event.content() != null && event.content().isPresent()) {
                            Content eventContent = event.content().get();
                            if (eventContent.parts() != null && eventContent.parts().isPresent()) {
                                for (Part part : eventContent.parts().get()) {
                                    if (part.text() != null && part.text().isPresent()) {
                                        onChunk.accept(part.text().get());
                                    }
                                }
                            }
                        }
                    },
                    onError::accept,
                    onComplete::run
            );
        } catch (Exception e) {
            onError.accept(e);
        }
    }
}
