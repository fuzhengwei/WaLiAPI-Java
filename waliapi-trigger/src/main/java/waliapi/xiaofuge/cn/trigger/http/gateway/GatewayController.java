package waliapi.xiaofuge.cn.trigger.http.gateway;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyEmitter;
import waliapi.xiaofuge.cn.api.IProxyService;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 网关代理 API — OpenAI 兼容端点
 *
 * 路由:
 *   POST /v1/chat/completions   — OpenAI Chat Completions
 *   POST /v1/completions        — OpenAI Completions
 *   POST /v1/responses          — OpenAI Responses API
 *   POST /v1/messages           — Anthropic Messages API
 *   POST /v1/embeddings         — Embeddings
 *   GET  /v1/models             — List models
 *   POST /v1/images/generations — Image generation
 *   POST /v1/audio/transcriptions — Audio transcription
 *   POST /v1/audio/speech       — Text to speech
 *   GET  /health                — Health check
 */
@Slf4j
@RestController
public class GatewayController {

    private final IProxyService proxyService;
    private final ExecutorService streamExecutor = Executors.newCachedThreadPool();

    public GatewayController(IProxyService proxyService) {
        this.proxyService = proxyService;
    }

    @PostMapping("/v1/chat/completions")
    public Object chatCompletions(@RequestBody String body, HttpServletRequest request, HttpServletResponse response) {
        String accept = request.getHeader("Accept");
        if (accept != null && accept.contains("text/event-stream")) {
            forwardStream(body, request, response);
            return null;
        }
        // Check body for "stream": true
        if (body != null && body.contains("\"stream\"") && body.contains("true")) {
            forwardStream(body, request, response);
            return null;
        }
        return proxyService.forward(body, request, response);
    }

    @PostMapping("/v1/completions")
    public Object completions(@RequestBody String body, HttpServletRequest request, HttpServletResponse response) {
        return proxyService.forward(body, request, response);
    }

    @PostMapping("/v1/responses")
    public Object responses(@RequestBody String body, HttpServletRequest request, HttpServletResponse response) {
        return proxyService.forward(body, request, response);
    }

    @PostMapping("/v1/messages")
    public Object messages(@RequestBody String body, HttpServletRequest request, HttpServletResponse response) {
        return proxyService.forward(body, request, response);
    }

    @PostMapping("/v1/embeddings")
    public Object embeddings(@RequestBody String body, HttpServletRequest request, HttpServletResponse response) {
        return proxyService.forward(body, request, response);
    }

    @PostMapping("/v1/images/generations")
    public Object images(@RequestBody String body, HttpServletRequest request, HttpServletResponse response) {
        return proxyService.forward(body, request, response);
    }

    @PostMapping("/v1/audio/transcriptions")
    public Object transcriptions(@RequestBody String body, HttpServletRequest request, HttpServletResponse response) {
        return proxyService.forward(body, request, response);
    }

    @PostMapping("/v1/audio/speech")
    public Object speech(@RequestBody String body, HttpServletRequest request, HttpServletResponse response) {
        return proxyService.forward(body, request, response);
    }

    @GetMapping("/v1/models")
    public Object models() {
        // Return a simple model list
        return "{\"object\":\"list\",\"data\":[{\"id\":\"gpt-4o\",\"object\":\"model\",\"owned_by\":\"openai\"}]}";
    }

    @GetMapping({"/health", "/api/v1/health"})
    public Object health() {
        return java.util.Map.of("status", "ok", "service", "WaLiAPI-Java", "version", "1.0.0");
    }

    private void forwardStream(String body, HttpServletRequest request, HttpServletResponse response) {
        response.setContentType("text/event-stream");
        response.setHeader("Cache-Control", "no-cache");
        response.setHeader("Connection", "keep-alive");

        ResponseBodyEmitter emitter = new ResponseBodyEmitter(300000L);
        try {
            // Write SSE headers
            response.flushBuffer();
            proxyService.forwardStream(body, request, response);
        } catch (Exception e) {
            log.error("Stream forward error", e);
        }
    }
}
