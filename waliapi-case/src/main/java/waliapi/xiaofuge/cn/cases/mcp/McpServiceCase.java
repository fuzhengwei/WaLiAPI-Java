package waliapi.xiaofuge.cn.cases.mcp;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import waliapi.xiaofuge.cn.api.IKbService;
import waliapi.xiaofuge.cn.api.IWikiService;
import waliapi.xiaofuge.cn.api.dto.*;
import waliapi.xiaofuge.cn.cases.wiki.IWikiServiceCase;

import java.util.*;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
@Service
public class McpServiceCase {

    private final IKbService kbService;
    private final IWikiServiceCase wikiServiceCase;

    public McpServiceCase(IKbService kbService, IWikiServiceCase wikiServiceCase) {
        this.kbService = kbService;
        this.wikiServiceCase = wikiServiceCase;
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
                        Map.of( "object",
                                "properties", Map.of(),
                                "required", List.of()
                        )
                ),
                // ==================== Wiki 工具 ====================
                createToolDefinition(
                        "list_wiki_projects",
                        "List all Wiki projects with page counts and source counts. "
                                + "Use this when the user wants to see available Wiki projects.",
                        Map.of("type", "object", "properties", Map.of(), "required", List.of())
                ),
                createToolDefinition(
                        "get_wiki_project",
                        "Get detailed information about a specific Wiki project, including statistics, tags, and page overview.",
                        Map.of(
                                "type", "object",
                                "properties", Map.of("project_id", Map.of("type", "string", "description", "The Wiki project ID")),
                                "required", List.of("project_id")
                        )
                ),
                createToolDefinition(
                        "create_wiki_project",
                        "Create a new Wiki project for structured knowledge management.",
                        Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "name", Map.of("type", "string", "description", "Project name"),
                                        "description", Map.of("type", "string", "description", "Project description")
                                ),
                                "required", List.of("name")
                        )
                ),
                createToolDefinition(
                        "delete_wiki_project",
                        "Delete a Wiki project and all its pages, sources, and graph edges.",
                        Map.of(
                                "type", "object",
                                "properties", Map.of("project_id", Map.of("type", "string", "description", "The Wiki project ID to delete")),
                                "required", List.of("project_id")
                        )
                ),
                createToolDefinition(
                        "list_wiki_pages",
                        "List all pages in a Wiki project with paths, titles, and types.",
                        Map.of(
                                "type", "object",
                                "properties", Map.of("project_id", Map.of("type", "string", "description", "The Wiki project ID")),
                                "required", List.of("project_id")
                        )
                ),
                createToolDefinition(
                        "get_wiki_page",
                        "Read the full Markdown content of a specific Wiki page.",
                        Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "project_id", Map.of("type", "string", "description", "The Wiki project ID"),
                                        "path", Map.of("type", "string", "description", "The page path (e.g. 'index.md' or 'guides/api.md')")
                                ),
                                "required", List.of("project_id", "path")
                        )
                ),
                createToolDefinition(
                        "save_wiki_page",
                        "Create or update a Wiki page with Markdown content. Automatically extracts frontmatter tags and wikilinks.",
                        Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "project_id", Map.of("type", "string", "description", "The Wiki project ID"),
                                        "path", Map.of("type", "string", "description", "The page path"),
                                        "content", Map.of("type", "string", "description", "The Markdown content (with optional frontmatter)")
                                ),
                                "required", List.of("project_id", "path", "content")
                        )
                ),
                createToolDefinition(
                        "delete_wiki_page",
                        "Delete a Wiki page from a project.",
                        Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "project_id", Map.of("type", "string", "description", "The Wiki project ID"),
                                        "path", Map.of("type", "string", "description", "The page path to delete")
                                ),
                                "required", List.of("project_id", "path")
                        )
                ),
                createToolDefinition(
                        "search_wiki",
                        "Search Wiki pages by title, path, or content. Returns matching pages with snippets.",
                        Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "project_id", Map.of("type", "string", "description", "The Wiki project ID"),
                                        "query", Map.of("type", "string", "description", "The search query"),
                                        "limit", Map.of("type", "integer", "description", "Max results (default: 10)", "default", 10)
                                ),
                                "required", List.of("project_id", "query")
                        )
                ),
                createToolDefinition(
                        "ask_wiki",
                        "Ask a question to a Wiki project and get an AI-generated answer based on Wiki pages (not chunks). Returns answer with source citations.",
                        Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "project_id", Map.of("type", "string", "description", "The Wiki project ID"),
                                        "question", Map.of("type", "string", "description", "The question to ask"),
                                        "top_k", Map.of("type", "integer", "description", "Number of pages to retrieve (default: 5)", "default", 5)
                                ),
                                "required", List.of("project_id", "question")
                        )
                ),
                createToolDefinition(
                        "get_wiki_tags",
                        "Get tags extracted from Wiki page frontmatter, sorted by frequency.",
                        Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "project_id", Map.of("type", "string", "description", "The Wiki project ID"),
                                        "limit", Map.of("type", "integer", "description", "Max tags to return (default: 15)", "default", 15)
                                ),
                                "required", List.of("project_id")
                        )
                ),
                createToolDefinition(
                        "get_wiki_graph",
                        "Get the knowledge graph of a Wiki project: nodes (pages) and edges (wikilinks). Useful for visualizing knowledge connections.",
                        Map.of(
                                "type", "object",
                                "properties", Map.of("project_id", Map.of("type", "string", "description", "The Wiki project ID")),
                                "required", List.of("project_id")
                        )
                ),
                createToolDefinition(
                        "list_wiki_sources",
                        "List source files in a Wiki project and their ingestion status (pending/ingested/failed).",
                        Map.of(
                                "type", "object",
                                "properties", Map.of("project_id", Map.of("type", "string", "description", "The Wiki project ID")),
                                "required", List.of("project_id")
                        )
                ),
                createToolDefinition(
                        "ingest_wiki_source",
                        "Trigger ingestion of a Wiki source file: parse document → generate structured pages via LLM → extract tags and wikilinks → build graph.",
                        Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "project_id", Map.of("type", "string", "description", "The Wiki project ID"),
                                        "source_id", Map.of("type", "string", "description", "The source file ID to ingest")
                                ),
                                "required", List.of("project_id", "source_id")
                        )
                ),
                createToolDefinition(
                        "add_wiki_source",
                        "Add a new source file to a Wiki project for later ingestion.",
                        Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "project_id", Map.of("type", "string", "description", "The Wiki project ID"),
                                        "filename", Map.of("type", "string", "description", "The source filename"),
                                        "source_type", Map.of("type", "string", "description", "Source type: file, url, or git", "default", "file"),
                                        "content", Map.of("type", "string", "description", "The file content (for type=file)")
                                ),
                                "required", List.of("project_id", "filename")
                        )
                ),
                createToolDefinition(
                        "delete_wiki_source",
                        "Delete a source file from a Wiki project.",
                        Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "project_id", Map.of("type", "string", "description", "The Wiki project ID"),
                                        "source_id", Map.of("type", "string", "description", "The source file ID to delete")
                                ),
                                "required", List.of("project_id", "source_id")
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
                // Knowledge Base tools
                case "ask_knowledge_base" -> handleAsk(arguments);
                case "search_knowledge_base" -> handleSearch(arguments);
                case "list_knowledge_bases" -> handleList();
                // Wiki tools
                case "list_wiki_projects" -> handleListWikiProjects();
                case "get_wiki_project" -> handleGetWikiProject(arguments);
                case "create_wiki_project" -> handleCreateWikiProject(arguments);
                case "delete_wiki_project" -> handleDeleteWikiProject(arguments);
                case "list_wiki_pages" -> handleListWikiPages(arguments);
                case "get_wiki_page" -> handleGetWikiPage(arguments);
                case "save_wiki_page" -> handleSaveWikiPage(arguments);
                case "delete_wiki_page" -> handleDeleteWikiPage(arguments);
                case "search_wiki" -> handleSearchWiki(arguments);
                case "ask_wiki" -> handleAskWiki(arguments);
                case "get_wiki_tags" -> handleGetWikiTags(arguments);
                case "get_wiki_graph" -> handleGetWikiGraph(arguments);
                case "list_wiki_sources" -> handleListWikiSources(arguments);
                case "ingest_wiki_source" -> handleIngestWikiSource(arguments);
                case "add_wiki_source" -> handleAddWikiSource(arguments);
                case "delete_wiki_source" -> handleDeleteWikiSource(arguments);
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

    // ==================== Wiki 工具处理 ====================

    private Map<String, Object> handleListWikiProjects() {
        List<WikiProjectDTO> projects = wikiServiceCase.listProjects();
        List<Map<String, Object>> projectList = new ArrayList<>();
        for (WikiProjectDTO p : projects) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", p.getId());
            item.put("name", p.getName());
            item.put("description", p.getDescription());
            projectList.add(item);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("content", List.of(Map.of("type", "text", "text", String.format("Found %d Wiki project(s)", projects.size()))));
        result.put("projects", projectList);
        return result;
    }

    private Map<String, Object> handleGetWikiProject(Map<String, Object> args) {
        String projectId = (String) args.get("project_id");
        if (projectId == null) return errorResult("project_id is required");
        WikiProjectDTO project = wikiServiceCase.getProject(projectId);
        if (project == null) return errorResult("Project not found: " + projectId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("content", List.of(Map.of("type", "text", "text", String.format("Project: %s", project.getName()))));
        result.put("project", project);
        return result;
    }

    private Map<String, Object> handleCreateWikiProject(Map<String, Object> args) {
        String name = (String) args.get("name");
        if (name == null) return errorResult("name is required");
        CreateWikiProjectDTO dto = new CreateWikiProjectDTO();
        dto.setName(name);
        dto.setDescription((String) args.get("description"));
        WikiProjectDTO project = wikiServiceCase.createProject(dto);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("content", List.of(Map.of("type", "text", "text", String.format("Created Wiki project: %s (id: %s)", project.getName(), project.getId()))));
        result.put("project", project);
        return result;
    }

    private Map<String, Object> handleDeleteWikiProject(Map<String, Object> args) {
        String projectId = (String) args.get("project_id");
        if (projectId == null) return errorResult("project_id is required");
        boolean deleted = wikiServiceCase.deleteProject(projectId);
        return Map.of("content", List.of(Map.of("type", "text", "text", deleted ? "Project deleted: " + projectId : "Failed to delete project")), "isError", !deleted);
    }

    private Map<String, Object> handleListWikiPages(Map<String, Object> args) {
        String projectId = (String) args.get("project_id");
        if (projectId == null) return errorResult("project_id is required");
        List<WikiPageDTO> pages = wikiServiceCase.listPages(projectId);
        List<Map<String, Object>> pageList = new ArrayList<>();
        for (WikiPageDTO p : pages) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("path", p.getPath());
            item.put("title", p.getTitle());
            item.put("type", p.getPageType());
            pageList.add(item);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("content", List.of(Map.of("type", "text", "text", String.format("Found %d page(s)", pages.size()))));
        result.put("pages", pageList);
        return result;
    }

    private Map<String, Object> handleGetWikiPage(Map<String, Object> args) {
        String projectId = (String) args.get("project_id");
        String path = (String) args.get("path");
        if (projectId == null || path == null) return errorResult("project_id and path are required");
        WikiPageDTO page = wikiServiceCase.getPage(projectId, path);
        if (page == null) return errorResult("Page not found: " + path);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("content", List.of(Map.of("type", "text", "text", page.getContent() != null ? page.getContent() : "")));
        result.put("page", page);
        return result;
    }

    private Map<String, Object> handleSaveWikiPage(Map<String, Object> args) {
        String projectId = (String) args.get("project_id");
        String path = (String) args.get("path");
        String content = (String) args.get("content");
        if (projectId == null || path == null || content == null) return errorResult("project_id, path, and content are required");
        boolean saved = wikiServiceCase.updatePage(projectId, path, content, null, null);
        return Map.of("content", List.of(Map.of("type", "text", "text", saved ? "Page saved: " + path : "Failed to save page")), "isError", !saved);
    }

    private Map<String, Object> handleDeleteWikiPage(Map<String, Object> args) {
        String projectId = (String) args.get("project_id");
        String path = (String) args.get("path");
        if (projectId == null || path == null) return errorResult("project_id and path are required");
        boolean deleted = wikiServiceCase.deletePage(projectId, path);
        return Map.of("content", List.of(Map.of("type", "text", "text", deleted ? "Page deleted: " + path : "Failed to delete page")), "isError", !deleted);
    }

    private Map<String, Object> handleSearchWiki(Map<String, Object> args) {
        String projectId = (String) args.get("project_id");
        String query = (String) args.get("query");
        if (projectId == null || query == null) return errorResult("project_id and query are required");
        Integer limit = args.get("limit") instanceof Number n ? n.intValue() : 10;
        List<WikiSearchResultDTO> results = wikiServiceCase.search(projectId, query, limit);
        List<Map<String, Object>> contentItems = new ArrayList<>();
        for (WikiSearchResultDTO r : results) {
            contentItems.add(Map.of("type", "text", "text", String.format("[Score: %.2f] %s — %s", r.getScore(), r.getTitle(), r.getSnippet())));
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("content", contentItems.isEmpty() ? List.of(Map.of("type", "text", "text", "No results found")) : contentItems);
        result.put("resultCount", results.size());
        return result;
    }

    private Map<String, Object> handleAskWiki(Map<String, Object> args) {
        String projectId = (String) args.get("project_id");
        String question = (String) args.get("question");
        if (projectId == null || question == null) return errorResult("project_id and question are required");
        Integer topK = args.get("top_k") instanceof Number n ? n.intValue() : 5;
        WikiAskRequestDTO request = new WikiAskRequestDTO();
        request.setQuestion(question);
        request.setTopK(topK);
        WikiAskResponseDTO answer = wikiServiceCase.ask(projectId, request);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("content", List.of(Map.of("type", "text", "text", answer.getAnswer() != null ? answer.getAnswer() : "No answer generated")));
        result.put("sources", answer.getSources());
        return result;
    }

    private Map<String, Object> handleGetWikiTags(Map<String, Object> args) {
        String projectId = (String) args.get("project_id");
        if (projectId == null) return errorResult("project_id is required");
        Integer limit = args.get("limit") instanceof Number n ? n.intValue() : 15;
        List<WikiTagDTO> tags = wikiServiceCase.getTags(projectId, limit);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("content", List.of(Map.of("type", "text", "text", String.format("Found %d tag(s)", tags.size()))));
        result.put("tags", tags);
        return result;
    }

    private Map<String, Object> handleGetWikiGraph(Map<String, Object> args) {
        String projectId = (String) args.get("project_id");
        if (projectId == null) return errorResult("project_id is required");
        WikiGraphDataDTO graph = wikiServiceCase.getGraph(projectId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("content", List.of(Map.of("type", "text", "text", String.format("Graph: %d nodes, %d edges", graph.getNodes().size(), graph.getEdges().size()))));
        result.put("graph", graph);
        return result;
    }

    private Map<String, Object> handleListWikiSources(Map<String, Object> args) {
        String projectId = (String) args.get("project_id");
        if (projectId == null) return errorResult("project_id is required");
        List<WikiSourceDTO> sources = wikiServiceCase.listSources(projectId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("content", List.of(Map.of("type", "text", "text", String.format("Found %d source(s)", sources.size()))));
        result.put("sources", sources);
        return result;
    }

    private Map<String, Object> handleIngestWikiSource(Map<String, Object> args) {
        String projectId = (String) args.get("project_id");
        String sourceId = (String) args.get("source_id");
        if (projectId == null || sourceId == null) return errorResult("project_id and source_id are required");
        Map<String, Object> ingestResult = wikiServiceCase.ingestSource(projectId, sourceId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("content", List.of(Map.of("type", "text", "text", "Ingestion triggered for source: " + sourceId)));
        result.put("result", ingestResult);
        return result;
    }

    private Map<String, Object> handleAddWikiSource(Map<String, Object> args) {
        String projectId = (String) args.get("project_id");
        String filename = (String) args.get("filename");
        if (projectId == null || filename == null) return errorResult("project_id and filename are required");
        AddWikiSourceDTO dto = new AddWikiSourceDTO();
        dto.setFilename(filename);
        dto.setSourceType((String) args.getOrDefault("source_type", "file"));
        dto.setContent((String) args.get("content"));
        Map<String, Object> addResult = wikiServiceCase.addSource(projectId, dto);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("content", List.of(Map.of("type", "text", "text", "Source added: " + filename)));
        result.put("result", addResult);
        return result;
    }

    private Map<String, Object> handleDeleteWikiSource(Map<String, Object> args) {
        String projectId = (String) args.get("project_id");
        String sourceId = (String) args.get("source_id");
        if (projectId == null || sourceId == null) return errorResult("project_id and source_id are required");
        boolean deleted = wikiServiceCase.deleteSource(projectId, sourceId);
        return Map.of("content", List.of(Map.of("type", "text", "text", deleted ? "Source deleted: " + sourceId : "Failed to delete source")), "isError", !deleted);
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
