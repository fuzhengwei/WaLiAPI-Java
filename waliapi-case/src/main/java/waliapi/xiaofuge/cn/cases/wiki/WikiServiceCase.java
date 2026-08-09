package waliapi.xiaofuge.cn.cases.wiki;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import waliapi.xiaofuge.cn.api.dto.*;
import waliapi.xiaofuge.cn.domain.wiki.adapter.repository.IWikiRepository;
import waliapi.xiaofuge.cn.domain.wiki.model.entity.*;
import waliapi.xiaofuge.cn.domain.wiki.service.IWikiGraphService;
import waliapi.xiaofuge.cn.domain.wiki.service.IWikiIngestService;
import waliapi.xiaofuge.cn.domain.wiki.service.IWikiRagService;
import waliapi.xiaofuge.cn.domain.wiki.service.IWikiSearchService;

import java.time.OffsetDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Wiki 用例实现 - 编排各领域服务
 *
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
@Service
public class WikiServiceCase implements IWikiServiceCase {

    private final IWikiRepository wikiRepository;
    private final IWikiIngestService ingestService;
    private final IWikiSearchService searchService;
    private final IWikiGraphService graphService;
    private final IWikiRagService ragService;

    public WikiServiceCase(IWikiRepository wikiRepository,
                           IWikiIngestService ingestService,
                           IWikiSearchService searchService,
                           IWikiGraphService graphService,
                           IWikiRagService ragService) {
        this.wikiRepository = wikiRepository;
        this.ingestService = ingestService;
        this.searchService = searchService;
        this.graphService = graphService;
        this.ragService = ragService;
    }

    // ==================== 项目管理 ====================

    @Override
    public WikiProjectDTO createProject(CreateWikiProjectDTO dto) {
        String now = OffsetDateTime.now().toString();
        String id = UUID.randomUUID().toString();

        WikiProjectEntity entity = WikiProjectEntity.builder()
                .id(id)
                .name(dto.getName())
                .description(dto.getDescription())
                .status(1)
                .schemaText(dto.getSchemaText())
                .wikiDir("wiki")
                .ingestModel(dto.getIngestModel() != null ? dto.getIngestModel() : "gpt-4.1")
                .chatModel(dto.getChatModel() != null ? dto.getChatModel() : "gpt-4.1")
                .ingestChannelId(dto.getIngestChannelId())
                .chatChannelId(dto.getChatChannelId())
                .mcpEnabled(0)
                .sourceCount(0)
                .pageCount(0)
                .createdAt(now)
                .updatedAt(now)
                .build();

        wikiRepository.saveProject(entity);
        return toProjectDTO(entity);
    }

    @Override
    public WikiProjectDTO getProject(String id) {
        WikiProjectEntity entity = wikiRepository.findProjectById(id);
        return entity != null ? toProjectDTO(entity) : null;
    }

    @Override
    public List<WikiProjectDTO> listProjects() {
        return wikiRepository.findAllProjects().stream()
                .map(this::toProjectDTO)
                .collect(Collectors.toList());
    }

    @Override
    public boolean updateProject(String id, UpdateWikiProjectDTO dto) {
        WikiProjectEntity existing = wikiRepository.findProjectById(id);
        if (existing == null) return false;

        if (dto.getName() != null) existing.setName(dto.getName());
        if (dto.getDescription() != null) existing.setDescription(dto.getDescription());
        if (dto.getStatus() != null) existing.setStatus(dto.getStatus());
        if (dto.getSchemaText() != null) existing.setSchemaText(dto.getSchemaText());
        if (dto.getIngestModel() != null) existing.setIngestModel(dto.getIngestModel());
        if (dto.getChatModel() != null) existing.setChatModel(dto.getChatModel());
        if (dto.getIngestChannelId() != null) existing.setIngestChannelId(dto.getIngestChannelId());
        if (dto.getChatChannelId() != null) existing.setChatChannelId(dto.getChatChannelId());
        if (dto.getMcpEnabled() != null) existing.setMcpEnabled(dto.getMcpEnabled());
        existing.setUpdatedAt(OffsetDateTime.now().toString());

        wikiRepository.updateProject(existing);
        return true;
    }

    @Override
    public boolean deleteProject(String id) {
        wikiRepository.deleteProjectById(id);
        return true;
    }

    // ==================== 页面管理 ====================

    @Override
    public WikiPageDTO getPage(String projectId, String path) {
        WikiPageEntity entity = wikiRepository.findPageByProjectIdAndPath(projectId, path);
        return entity != null ? toPageDTO(entity) : null;
    }

    @Override
    public List<WikiPageDTO> listPages(String projectId) {
        return wikiRepository.findPagesByProjectId(projectId).stream()
                .map(this::toPageDTO)
                .collect(Collectors.toList());
    }

    @Override
    public boolean deletePage(String projectId, String path) {
        wikiRepository.deletePage(projectId, path);
        return true;
    }

    @Override
    public boolean updatePage(String projectId, String path, String content, String title, String tags) {
        // 更新页面内容
        String contentHash = sha256(content);
        long tokenCount = content.length() / 4;
        List<String> wikilinks = extractWikilinks(content);
        String wikilinksStr = String.join(",", wikilinks);

        wikiRepository.updatePageContent(projectId, path, content, contentHash, tokenCount, wikilinksStr);

        // 增量更新图谱
        graphService.updateGraphForPage(projectId, path, wikilinks);

        return true;
    }

    // ==================== 来源管理 ====================

    @Override
    public List<WikiSourceDTO> listSources(String projectId) {
        return wikiRepository.findSourcesByProjectId(projectId).stream()
                .map(this::toSourceDTO)
                .collect(Collectors.toList());
    }

    @Override
    public Map<String, Object> addSource(String projectId, AddWikiSourceDTO dto) {
        String now = OffsetDateTime.now().toString();
        String sourceId = UUID.randomUUID().toString();

        WikiSourceEntity entity = WikiSourceEntity.builder()
                .id(sourceId)
                .projectId(projectId)
                .sourceType(dto.getSourceType() != null ? dto.getSourceType() : "file")
                .filename(dto.getFilename())
                .filePath(dto.getFilePath())
                .sourceUrl(dto.getSourceUrl())
                .content(dto.getContent())
                .status("pending")
                .pageCount(0)
                .createdAt(now)
                .build();

        wikiRepository.saveSource(entity);

        return Map.of("sourceId", sourceId, "status", "pending");
    }

    @Override
    public boolean deleteSource(String projectId, String sourceId) {
        wikiRepository.deleteSourceById(sourceId);
        return true;
    }

    @Override
    public Map<String, Object> ingestSource(String projectId, String sourceId) {
        String taskId = ingestService.ingestSource(projectId, sourceId);
        return Map.of("taskId", taskId, "status", "started");
    }

    @Override
    public Map<String, Object> rescanSources(String projectId) {
        List<String> taskIds = ingestService.rescanSources(projectId);
        return Map.of("taskIds", taskIds, "status", "started", "count", taskIds.size());
    }

    @Override
    public Map<String, Object> getQueueStatus(String projectId) {
        return ingestService.getQueueStatus(projectId);
    }

    // ==================== Ingest 任务 ====================

    @Override
    public Map<String, Object> getTask(String projectId, String taskId) {
        WikiIngestTaskEntity task = ingestService.getTask(projectId, taskId);
        if (task == null) return Map.of();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", task.getId());
        result.put("status", task.getStatus());
        result.put("progress", task.getProgress());
        result.put("doneSteps", task.getDoneSteps());
        result.put("totalSteps", task.getTotalSteps());
        result.put("resultJson", task.getResultJson());
        result.put("errorMessage", task.getErrorMessage());
        result.put("createdAt", task.getCreatedAt());
        result.put("completedAt", task.getCompletedAt());
        return result;
    }

    @Override
    public List<Map<String, Object>> listTasks(String projectId) {
        return ingestService.listTasks(projectId).stream()
                .map(task -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", task.getId());
                    m.put("sourceId", task.getSourceId());
                    m.put("status", task.getStatus());
                    m.put("progress", task.getProgress());
                    m.put("createdAt", task.getCreatedAt());
                    m.put("completedAt", task.getCompletedAt());
                    return m;
                })
                .collect(Collectors.toList());
    }

    // ==================== 搜索 ====================

    @Override
    public List<WikiSearchResultDTO> search(String projectId, String query, Integer limit) {
        return search(projectId, query, limit, "keyword");
    }

    @Override
    public List<WikiSearchResultDTO> search(String projectId, String query, Integer limit, String mode) {
        int actualLimit = limit != null ? limit : 10;
        List<WikiSearchResultEntity> results;

        if (searchService instanceof waliapi.xiaofuge.cn.domain.wiki.service.search.WikiSearchService wss) {
            results = wss.search(projectId, query, actualLimit, mode);
        } else {
            results = searchService.search(projectId, query, actualLimit);
        }

        return results.stream()
                .map(r -> WikiSearchResultDTO.builder()
                        .pageId(r.getPageId())
                        .path(r.getPath())
                        .title(r.getTitle())
                        .score(r.getScore())
                        .snippet(r.getSnippet())
                        .pageType(r.getPageType())
                        .searchMode(r.getSearchMode())
                        .build())
                .collect(Collectors.toList());
    }

    // ==================== 问答 ====================

    @Override
    public WikiAskResponseDTO ask(String projectId, WikiAskRequestDTO request) {
        int topK = request.getTopK() != null ? request.getTopK() : 5;
        String searchMode = request.getSearchMode() != null ? request.getSearchMode() : "hybrid";

        WikiRagAnswerEntity answer;
        if (ragService instanceof waliapi.xiaofuge.cn.domain.wiki.service.rag.WikiRagService wrs) {
            answer = wrs.ask(projectId, request.getQuestion(), topK, request.getModel(),
                    request.getHistory(), searchMode);
        } else {
            answer = ragService.ask(projectId, request.getQuestion(), topK, request.getModel(),
                    request.getHistory());
        }

        List<Map<String, Object>> sources = answer.getSources() != null
                ? answer.getSources().stream()
                        .map(s -> {
                            Map<String, Object> m = new LinkedHashMap<>();
                            m.put("path", s.getPath());
                            m.put("title", s.getTitle());
                            m.put("score", s.getScore());
                            m.put("snippet", s.getSnippet());
                            return m;
                        })
                        .collect(Collectors.toList())
                : List.of();

        return WikiAskResponseDTO.builder()
                .answer(answer.getAnswer())
                .sources(sources)
                .usage(answer.getUsage())
                .build();
    }

    // ==================== 图谱 ====================

    @Override
    public WikiGraphDataDTO getGraph(String projectId) {
        WikiGraphDataEntity graph = graphService.buildGraph(projectId);
        return convertGraphData(graph);
    }

    @Override
    public WikiGraphDataDTO getGraph(String projectId, String edgeType) {
        WikiGraphDataEntity graph;
        if (graphService instanceof waliapi.xiaofuge.cn.domain.wiki.service.graph.WikiGraphService wgs && edgeType != null) {
            graph = wgs.buildGraph(projectId, edgeType);
        } else {
            graph = graphService.buildGraph(projectId);
        }
        return convertGraphData(graph);
    }

    @Override
    public WikiGraphDataDTO getSubGraph(String projectId, String centerPath, int depth) {
        WikiGraphDataEntity graph;
        if (graphService instanceof waliapi.xiaofuge.cn.domain.wiki.service.graph.WikiGraphService wgs) {
            graph = wgs.buildSubGraph(projectId, centerPath, depth);
        } else {
            graph = graphService.buildGraph(projectId);
        }
        return convertGraphData(graph);
    }

    @Override
    public Map<String, Object> getGraphStats(String projectId) {
        if (graphService instanceof waliapi.xiaofuge.cn.domain.wiki.service.graph.WikiGraphService wgs) {
            return wgs.getGraphStats(projectId);
        }
        return Map.of();
    }

    @Override
    public Map<String, Object> rebuildGraph(String projectId) {
        graphService.rebuildGraph(projectId);
        return Map.of("status", "ok", "message", "图谱重建完成");
    }

    @Override
    public Map<String, Object> getGraphInsights(String projectId) {
        if (graphService instanceof waliapi.xiaofuge.cn.domain.wiki.service.graph.WikiGraphService wgs) {
            return wgs.getGraphInsights(projectId);
        }
        return Map.of();
    }

    private WikiGraphDataDTO convertGraphData(WikiGraphDataEntity graph) {
        return WikiGraphDataDTO.builder()
                .nodes(graph.getNodes() != null ? graph.getNodes().stream()
                        .map(n -> WikiGraphDataDTO.GraphNode.builder()
                                .id(n.getId())
                                .label(n.getLabel())
                                .path(n.getPath())
                                .nodeType(n.getNodeType())
                                .linkCount(n.getLinkCount())
                                .community(n.getCommunity())
                                .build())
                        .collect(Collectors.toList()) : List.of())
                .edges(graph.getEdges() != null ? graph.getEdges().stream()
                        .map(e -> WikiGraphDataDTO.GraphEdge.builder()
                                .source(e.getSource())
                                .target(e.getTarget())
                                .edgeType(e.getEdgeType())
                                .weight(e.getWeight())
                                .build())
                        .collect(Collectors.toList()) : List.of())
                .build();
    }

    // ==================== 标签 ====================

    @Override
    public List<WikiTagDTO> getTags(String projectId, Integer limit) {
        List<String> tags = wikiRepository.findTagsByProjectId(projectId);
        Map<String, Integer> tagCount = new LinkedHashMap<>();
        for (String tagStr : tags) {
            if (tagStr == null || tagStr.isEmpty()) continue;
            for (String t : tagStr.split(",")) {
                String trimmed = t.trim().replaceAll("[\\[\\]\"]", "");
                if (!trimmed.isEmpty()) {
                    tagCount.merge(trimmed, 1, Integer::sum);
                }
            }
        }
        int actualLimit = limit != null ? limit : 50;
        return tagCount.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(actualLimit)
                .map(e -> WikiTagDTO.builder().word(e.getKey()).count(e.getValue()).build())
                .collect(Collectors.toList());
    }

    // ==================== 统计 ====================

    @Override
    public Map<String, Object> getStats(String projectId) {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("pageCount", wikiRepository.countPagesByProjectId(projectId));
        stats.put("sourceCount", wikiRepository.countSourcesByProjectIdAndStatus(projectId, "ready"));
        stats.put("pendingReviews", wikiRepository.countPendingReviews(projectId));
        stats.put("pageTypes", wikiRepository.countPageTypesByProjectId(projectId));
        return stats;
    }

    // ==================== 对话历史 ====================

    @Override
    public List<Map<String, String>> getConversations(String projectId) {
        return wikiRepository.findSessionsByProjectId(projectId).stream()
                .map(s -> {
                    Map<String, String> m = new LinkedHashMap<>();
                    m.put("role", s.getRole());
                    m.put("content", s.getContent() != null ? s.getContent() : "");
                    m.put("createdAt", s.getCreatedAt() != null ? s.getCreatedAt() : "");
                    return m;
                })
                .collect(Collectors.toList());
    }

    @Override
    public boolean clearConversations(String projectId) {
        return wikiRepository.clearSessions(projectId);
    }

    // ==================== 转换方法 ====================

    private WikiProjectDTO toProjectDTO(WikiProjectEntity entity) {
        return WikiProjectDTO.builder()
                .id(entity.getId())
                .name(entity.getName())
                .description(entity.getDescription())
                .status(entity.getStatus())
                .schemaText(entity.getSchemaText())
                .wikiDir(entity.getWikiDir())
                .ingestModel(entity.getIngestModel())
                .chatModel(entity.getChatModel())
                .ingestChannelId(entity.getIngestChannelId())
                .chatChannelId(entity.getChatChannelId())
                .mcpEnabled(entity.getMcpEnabled())
                .sourceCount(entity.getSourceCount())
                .pageCount(entity.getPageCount())
                .lastIngestAt(entity.getLastIngestAt())
                .lastLintAt(entity.getLastLintAt())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    private WikiPageDTO toPageDTO(WikiPageEntity entity) {
        return WikiPageDTO.builder()
                .id(entity.getId())
                .projectId(entity.getProjectId())
                .path(entity.getPath())
                .title(entity.getTitle())
                .pageType(entity.getPageType())
                .contentHash(entity.getContentHash())
                .tokenCount(entity.getTokenCount())
                .wikilinks(entity.getWikilinks())
                .frontmatter(entity.getFrontmatter())
                .tags(entity.getTags())
                .status(entity.getStatus())
                .content(entity.getContent())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    private WikiSourceDTO toSourceDTO(WikiSourceEntity entity) {
        return WikiSourceDTO.builder()
                .id(entity.getId())
                .projectId(entity.getProjectId())
                .sourceType(entity.getSourceType())
                .filename(entity.getFilename())
                .filePath(entity.getFilePath())
                .sourceUrl(entity.getSourceUrl())
                .contentHash(entity.getContentHash())
                .fileSize(entity.getFileSize())
                .status(entity.getStatus())
                .pageCount(entity.getPageCount())
                .errorMessage(entity.getErrorMessage())
                .createdAt(entity.getCreatedAt())
                .ingestedAt(entity.getIngestedAt())
                .build();
    }

    private String sha256(String input) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(input.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    private List<String> extractWikilinks(String content) {
        List<String> links = new ArrayList<>();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\[\\[([^\\]]+?)(?:\\|[^\\]]+?)?\\]\\]").matcher(content);
        while (m.find()) links.add(m.group(1).trim());
        return links;
    }
}
