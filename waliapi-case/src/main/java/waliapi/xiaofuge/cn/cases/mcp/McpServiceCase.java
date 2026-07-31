package waliapi.xiaofuge.cn.cases.mcp;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import waliapi.xiaofuge.cn.api.IKbService;
import waliapi.xiaofuge.cn.api.dto.*;

import java.util.*;

/**
 * MCP 服务用例
 * 对应 Rust 版 mcp/handlers.rs
 * <p>
 * 提供 3 个 MCP 工具:
 * 1. ask_knowledge_base - RAG 问答
 * 2. search_knowledge_base - 知识库搜索
 * 3. list_knowledge_bases - 列出所有知识库
 */
@Slf4j
@Service
public class McpServiceCase {

    private final IKbService kbService;

    public McpServiceCase(IKbService kbService) {
        this.kbService = kbService;
    }

    /**
     * 列出所有可用工具
     */
    public Map<String, Object> listTools() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("tools", List.of(
                createToolDefinition(
                        "ask_knowledge_base",
                        "Ask a question to a specific knowledge base and get an AI-generated answer with sources. "
                                + "Use this when the user wants to get an answer from the knowledge base.",
                        Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "kb_id", Map.of("type", "string", "description", "The knowledge base ID"),
                                        "question", Map.of("type", "string", "description", "The question to ask"),
                                        "top_k", Map.of("type", "integer", "description", "Number of chunks to retrieve (default: 5)", "default", 5),
                                        "search_mode", Map.of("type", "string", "description", "Search mode: keyword, vector, or hybrid", "default", "hybrid")
                                ),
                                "required", List.of("kb_id", "question")
                        )
                ),
                createToolDefinition(
                        "search_knowledge_base",
                        "Search a knowledge base for relevant chunks without generating an answer. "
                                + "Use this when the user wants to find relevant content but doesn't need a synthesized answer.",
                        Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "kb_id", Map.of("type", "string", "description", "The knowledge base ID"),
                                        "query", Map.of("type", "string", "description", "The search query"),
                                        "top_k", Map.of("type", "integer", "description", "Number of results to return (default: 5)", "default", 5),
                                        "search_mode", Map.of("type", "string", "description", "Search mode: keyword, vector, or hybrid", "default", "keyword")
                                ),
                                "required", List.of("kb_id", "query")
                        )
                ),
                createToolDefinition(
                        "list_knowledge_bases",
                        "List all available knowledge bases. "
                                + "Use this when the user wants to see what knowledge bases are available.",
                        Map.of(
                                "type", "object",
                                "properties", Map.of(),
                                "required", List.of()
                        )
                )
        ));
        return result;
    }

    /**
     * 调用工具
     */
    public Map<String, Object> callTool(String toolName, Map<String, Object> arguments) {
        try {
            return switch (toolName) {
                case "ask_knowledge_base" -> handleAsk(arguments);
                case "search_knowledge_base" -> handleSearch(arguments);
                case "list_knowledge_bases" -> handleList();
                default -> errorResult("Unknown tool: " + toolName);
            };
        } catch (Exception e) {
            log.error("MCP 工具调用失败: {} -> {}", toolName, e.getMessage(), e);
            return errorResult(e.getMessage());
        }
    }

    // ==================== 工具处理 ====================

    private Map<String, Object> handleAsk(Map<String, Object> args) {
        String kbId = (String) args.get("kb_id");
        String question = (String) args.get("question");
        Integer topK = args.get("top_k") instanceof Number n ? n.intValue() : 5;
        String searchMode = (String) args.getOrDefault("search_mode", "hybrid");

        if (kbId == null || question == null) {
            return errorResult("kb_id and question are required");
        }

        KbAskRequestDTO request = new KbAskRequestDTO();
        request.setKbId(kbId);
        request.setQuestion(question);
        request.setTopK(topK);
        request.setSearchMode(searchMode);

        KbAskResponseDTO answer = kbService.ask(kbId, request);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("content", List.of(Map.of(
                "type", "text",
                "text", answer.getAnswer() != null ? answer.getAnswer() : "No answer generated"
        )));
        result.put("sources", answer.getSources());
        return result;
    }

    private Map<String, Object> handleSearch(Map<String, Object> args) {
        String kbId = (String) args.get("kb_id");
        String query = (String) args.get("query");
        Integer topK = args.get("top_k") instanceof Number n ? n.intValue() : 5;
        String searchMode = (String) args.getOrDefault("search_mode", "keyword");

        if (kbId == null || query == null) {
            return errorResult("kb_id and query are required");
        }

        KbSearchRequestDTO request = new KbSearchRequestDTO();
        request.setQuery(query);
        request.setTopK(topK);
        request.setSearchMode(searchMode);

        List<KbSearchResultDTO> results = kbService.searchKb(kbId, request);

        List<Map<String, Object>> contentItems = new ArrayList<>();
        for (KbSearchResultDTO r : results) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("type", "text");
            item.put("text", String.format("[Score: %.2f] %s", r.getScore(), r.getContent()));
            contentItems.add(item);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("content", contentItems);
        result.put("resultCount", results.size());
        return result;
    }

    private Map<String, Object> handleList() {
        List<KbKnowledgeBaseDTO> kbs = kbService.listKbs();

        List<Map<String, Object>> kbList = new ArrayList<>();
        for (KbKnowledgeBaseDTO kb : kbs) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", kb.getId());
            item.put("name", kb.getName());
            item.put("description", kb.getDescription());
            item.put("indexStatus", kb.getIndexStatus());
            kbList.add(item);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("content", List.of(Map.of(
                "type", "text",
                "text", String.format("Found %d knowledge base(s)", kbs.size())
        )));
        result.put("knowledgeBases", kbList);
        return result;
    }

    // ==================== 辅助方法 ====================

    private Map<String, Object> createToolDefinition(String name, String description, Map<String, Object> inputSchema) {
        Map<String, Object> tool = new LinkedHashMap<>();
        tool.put("name", name);
        tool.put("description", description);
        tool.put("inputSchema", inputSchema);
        return tool;
    }

    private Map<String, Object> errorResult(String message) {
        return Map.of("content", List.of(Map.of(
                "type", "text",
                "text", "Error: " + message
        )), "isError", true);
    }
}
