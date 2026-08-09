package waliapi.xiaofuge.cn.trigger.http.mcp;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import waliapi.xiaofuge.cn.cases.mcp.McpServiceCase;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
@RestController
@RequestMapping("/api/mcp")
public class McpController {

    private final McpServiceCase mcpServiceCase;
    private final ScheduledExecutorService sseScheduler = Executors.newScheduledThreadPool(2);

    public McpController(McpServiceCase mcpServiceCase) {
        this.mcpServiceCase = mcpServiceCase;
    }

    /**
     * SSE 端点 - 建立 MCP 连接
     */
    @GetMapping(value = "/sse", produces = "text/event-stream")
    public SseEmitter sse() {
        SseEmitter emitter = new SseEmitter(0L); // 无超时

        // 发送初始连接事件
        try {
            emitter.send(SseEmitter.event()
                    .name("connected")
                    .data("{\"status\":\"connected\",\"server\":\"WaLiAPI-MCP\",\"version\":\"1.0\"}"));
        } catch (Exception e) {
            log.error("SSE 连接发送失败", e);
        }

        // 心跳保持连接
        sseScheduler.scheduleAtFixedRate(() -> {
            try {
                emitter.send(SseEmitter.event()
                        .name("ping")
                        .data("{\"type\":\"ping\"}"));
            } catch (Exception e) {
                log.debug("SSE 心跳失败，客户端可能已断开");
            }
        }, 30, 30, TimeUnit.SECONDS);

        emitter.onCompletion(() -> log.info("SSE 连接关闭"));
        emitter.onTimeout(() -> log.info("SSE 连接超时"));
        emitter.onError(e -> log.debug("SSE 连接错误: {}", e.getMessage()));

        return emitter;
    }

    /**
     * 列出可用工具
     */
    @PostMapping("/tools/list")
    public Map<String, Object> listTools() {
        return mcpServiceCase.listTools();
    }

    /**
     * 调用工具
     */
    @PostMapping("/tools/call")
    public Map<String, Object> callTool(@RequestBody Map<String, Object> request) {
        String toolName = (String) request.get("name");
        @SuppressWarnings("unchecked")
        Map<String, Object> arguments = (Map<String, Object>) request.get("arguments");
        if (arguments == null) {
            arguments = Map.of();
        }
        return mcpServiceCase.callTool(toolName, arguments);
    }

    /**
     * MCP Server 信息
     */
    @GetMapping("/info")
    public Map<String, Object> info() {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("name", "WaLiAPI MCP Server");
        info.put("version", "1.0.0");
        info.put("transport", "sse");
        info.put("tools", List.of(
                "ask_knowledge_base", "search_knowledge_base", "list_knowledge_bases",
                "list_wiki_projects", "get_wiki_project", "create_wiki_project", "delete_wiki_project",
                "list_wiki_pages", "get_wiki_page", "save_wiki_page", "delete_wiki_page",
                "search_wiki", "ask_wiki", "get_wiki_tags", "get_wiki_graph",
                "list_wiki_sources", "ingest_wiki_source", "add_wiki_source", "delete_wiki_source"
        ));
        return info;
    }
}
