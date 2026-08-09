package waliapi.xiaofuge.cn.infrastructure.adapter.repository;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import waliapi.xiaofuge.cn.domain.wiki.adapter.repository.IWikiRepository;
import waliapi.xiaofuge.cn.domain.wiki.model.entity.*;
import waliapi.xiaofuge.cn.infrastructure.dao.*;
import waliapi.xiaofuge.cn.infrastructure.dao.po.*;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Wiki 仓储实现
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
@Repository
public class WikiRepository implements IWikiRepository {

    private final IWikiProjectDao projectDao;
    private final IWikiPageDao pageDao;
    private final IWikiSourceDao sourceDao;
    private final IWikiSessionDao sessionDao;
    private final IWikiIngestTaskDao taskDao;
    private final IWikiGraphEdgeDao graphEdgeDao;

    public WikiRepository(IWikiProjectDao projectDao,
                          IWikiPageDao pageDao,
                          IWikiSourceDao sourceDao,
                          IWikiSessionDao sessionDao,
                          IWikiIngestTaskDao taskDao,
                          IWikiGraphEdgeDao graphEdgeDao) {
        this.projectDao = projectDao;
        this.pageDao = pageDao;
        this.sourceDao = sourceDao;
        this.sessionDao = sessionDao;
        this.taskDao = taskDao;
        this.graphEdgeDao = graphEdgeDao;
    }

    // ==================== WikiProject ====================

    @Override
    public void saveProject(WikiProjectEntity entity) {
        projectDao.insert(toProjectPO(entity));
    }

    @Override
    public WikiProjectEntity findProjectById(String id) {
        WikiProjectPO po = projectDao.selectById(id);
        return po != null ? toProjectEntity(po) : null;
    }

    @Override
    public List<WikiProjectEntity> findAllProjects() {
        return projectDao.selectAll().stream()
                .map(this::toProjectEntity)
                .collect(Collectors.toList());
    }

    @Override
    public void updateProject(WikiProjectEntity entity) {
        projectDao.updateById(toProjectPO(entity));
    }

    @Override
    public void deleteProjectById(String id) {
        projectDao.deleteById(id);
    }

    // ==================== WikiPage ====================

    @Override
    public void savePage(WikiPageEntity entity) {
        pageDao.insert(toPagePO(entity));
    }

    @Override
    public WikiPageEntity findPageByProjectIdAndPath(String projectId, String path) {
        WikiPagePO po = pageDao.selectByProjectIdAndPath(projectId, path);
        return po != null ? toPageEntity(po) : null;
    }

    @Override
    public List<WikiPageEntity> findPagesByProjectId(String projectId) {
        return pageDao.selectByProjectId(projectId).stream()
                .map(this::toPageEntity)
                .collect(Collectors.toList());
    }

    @Override
    public void upsertPage(String projectId, String path, String title, String pageType,
                           String content, String contentHash, Long tokenCount, String wikilinks,
                           String frontmatter, String tags) {
        WikiPagePO existing = pageDao.selectByProjectIdAndPath(projectId, path);
        String now = OffsetDateTime.now().toString();

        WikiPagePO po = new WikiPagePO();
        po.setProjectId(projectId);
        po.setPath(path);
        po.setTitle(title);
        po.setPageType(pageType);
        po.setContent(content);
        po.setContentHash(contentHash);
        po.setTokenCount(tokenCount);
        po.setWikilinks(wikilinks);
        po.setFrontmatter(frontmatter);
        po.setTags(tags);
        po.setStatus("active");
        po.setUpdatedAt(now);

        if (existing != null) {
            po.setId(existing.getId());
            po.setCreatedAt(existing.getCreatedAt());
            pageDao.upsertPage(po);
        } else {
            po.setId(UUID.randomUUID().toString());
            po.setCreatedAt(now);
            pageDao.upsertPage(po);
        }
    }

    @Override
    public void deletePage(String projectId, String path) {
        pageDao.deleteByProjectIdAndPath(projectId, path);
    }

    @Override
    public void updatePageContent(String projectId, String path, String content, String contentHash,
                                  Long tokenCount, String wikilinks) {
        WikiPagePO existing = pageDao.selectByProjectIdAndPath(projectId, path);
        if (existing == null) return;
        existing.setContent(content);
        existing.setContentHash(contentHash);
        existing.setTokenCount(tokenCount);
        existing.setWikilinks(wikilinks);
        existing.setUpdatedAt(java.time.OffsetDateTime.now().toString());
        pageDao.upsertPage(existing);
    }

    @Override
    public void updateGraphEdgesForPage(String projectId, String sourcePage, List<WikiGraphEdgeEntity> newEdges) {
        // 先删旧边
        graphEdgeDao.deleteByProjectIdAndSourcePage(projectId, sourcePage);
        // 再插新边
        if (newEdges != null) {
            for (WikiGraphEdgeEntity edge : newEdges) {
                saveGraphEdge(edge);
            }
        }
    }

    // ==================== WikiSource ====================

    @Override
    public void saveSource(WikiSourceEntity entity) {
        sourceDao.insert(toSourcePO(entity));
    }

    @Override
    public List<WikiSourceEntity> findSourcesByProjectId(String projectId) {
        return sourceDao.selectByProjectId(projectId).stream()
                .map(this::toSourceEntity)
                .collect(Collectors.toList());
    }

    @Override
    public WikiSourceEntity findSourceById(String id) {
        WikiSourcePO po = sourceDao.selectById(id);
        return po != null ? toSourceEntity(po) : null;
    }

    @Override
    public void updateSourceStatus(String sourceId, String status, Integer pageCount, String errorMessage) {
        sourceDao.updateStatus(sourceId, status, pageCount, errorMessage);
    }

    @Override
    public void deleteSourceById(String sourceId) {
        sourceDao.deleteById(sourceId);
    }

    // ==================== WikiSession ====================

    @Override
    public void saveSession(String projectId, String role, String content, String sourcesJson, String model) {
        String now = OffsetDateTime.now().toString();
        WikiSessionPO po = new WikiSessionPO();
        po.setId(UUID.randomUUID().toString());
        po.setProjectId(projectId);
        po.setRole(role);
        po.setContent(content);
        po.setSourcesJson(sourcesJson);
        po.setModel(model);
        po.setTokensUsed(0L);
        po.setCreatedAt(now);
        sessionDao.insert(po);
    }

    @Override
    public List<WikiSessionEntity> findSessionsByProjectId(String projectId) {
        return sessionDao.selectByProjectId(projectId).stream()
                .map(po -> WikiSessionEntity.builder()
                        .id(po.getId())
                        .projectId(po.getProjectId())
                        .role(po.getRole())
                        .content(po.getContent())
                        .sourcesJson(po.getSourcesJson())
                        .model(po.getModel())
                        .tokensUsed(po.getTokensUsed())
                        .createdAt(po.getCreatedAt())
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    public boolean clearSessions(String projectId) {
        return sessionDao.deleteByProjectId(projectId) > 0;
    }

    // ==================== WikiIngestTask ====================

    @Override
    public String createTask(String projectId, String sourceId, String taskType) {
        String taskId = UUID.randomUUID().toString();
        String now = OffsetDateTime.now().toString();
        WikiIngestTaskPO po = new WikiIngestTaskPO();
        po.setId(taskId);
        po.setProjectId(projectId);
        po.setSourceId(sourceId);
        po.setTaskType(taskType);
        po.setStatus("pending");
        po.setProgress(0);
        po.setTotalSteps(0);
        po.setDoneSteps(0);
        po.setCreatedAt(now);
        taskDao.insert(po);
        return taskId;
    }

    @Override
    public void updateTaskStatus(String taskId, String status, Integer progress,
                                 Integer doneSteps, Integer totalSteps,
                                 String resultJson, String errorMessage) {
        String now = OffsetDateTime.now().toString();
        String startedAt = "running".equals(status) ? now : null;
        String completedAt = "completed".equals(status) || "failed".equals(status) ? now : null;
        taskDao.updateStatus(taskId, status, progress, doneSteps, totalSteps,
                resultJson, errorMessage, startedAt, completedAt);
    }

    @Override
    public List<WikiIngestTaskEntity> findTasksByProjectId(String projectId) {
        return taskDao.selectByProjectId(projectId).stream()
                .map(po -> WikiIngestTaskEntity.builder()
                        .id(po.getId())
                        .projectId(po.getProjectId())
                        .sourceId(po.getSourceId())
                        .taskType(po.getTaskType())
                        .status(po.getStatus())
                        .progress(po.getProgress())
                        .totalSteps(po.getTotalSteps())
                        .doneSteps(po.getDoneSteps())
                        .resultJson(po.getResultJson())
                        .errorMessage(po.getErrorMessage())
                        .createdAt(po.getCreatedAt())
                        .startedAt(po.getStartedAt())
                        .completedAt(po.getCompletedAt())
                        .build())
                .collect(Collectors.toList());
    }

    // ==================== WikiGraphEdge ====================

    @Override
    public void deleteGraphEdgesByProjectId(String projectId) {
        graphEdgeDao.deleteByProjectId(projectId);
    }

    @Override
    public void saveGraphEdge(WikiGraphEdgeEntity entity) {
        WikiGraphEdgePO po = new WikiGraphEdgePO();
        po.setId(entity.getId());
        po.setProjectId(entity.getProjectId());
        po.setSourcePage(entity.getSourcePage());
        po.setTargetPage(entity.getTargetPage());
        po.setEdgeType(entity.getEdgeType());
        po.setWeight(entity.getWeight());
        po.setCreatedAt(entity.getCreatedAt());
        graphEdgeDao.insert(po);
    }

    @Override
    public void deleteGraphEdgesBySourcePage(String projectId, String sourcePage) {
        graphEdgeDao.deleteByProjectIdAndSourcePage(projectId, sourcePage);
    }

    @Override
    public List<WikiGraphEdgeEntity> findGraphEdgesByProjectId(String projectId) {
        return graphEdgeDao.selectByProjectId(projectId).stream()
                .map(po -> WikiGraphEdgeEntity.builder()
                        .id(po.getId())
                        .projectId(po.getProjectId())
                        .sourcePage(po.getSourcePage())
                        .targetPage(po.getTargetPage())
                        .edgeType(po.getEdgeType())
                        .weight(po.getWeight())
                        .createdAt(po.getCreatedAt())
                        .build())
                .collect(Collectors.toList());
    }

    // ==================== Stats ====================

    @Override
    public int countPagesByProjectId(String projectId) {
        return pageDao.countByProjectId(projectId);
    }

    @Override
    public int countSourcesByProjectIdAndStatus(String projectId, String status) {
        return sourceDao.countByProjectIdAndStatus(projectId, status);
    }

    @Override
    public int countPendingReviews(String projectId) {
        // 暂无 review 表，返回 0
        return 0;
    }

    @Override
    public List<Map<String, Object>> countPageTypesByProjectId(String projectId) {
        return pageDao.countPageTypesByProjectId(projectId);
    }

    // ==================== Tags ====================

    @Override
    public List<String> findTagsByProjectId(String projectId) {
        return pageDao.selectTagsByProjectId(projectId);
    }

    // ==================== Page Search ====================

    @Override
    public List<WikiPageEntity> searchPagesByTitleOrPath(String projectId, String pattern, int limit) {
        return pageDao.searchByTitleOrPath(projectId, pattern, limit).stream()
                .map(this::toPageEntity)
                .collect(Collectors.toList());
    }

    @Override
    public List<WikiPageEntity> findActivePagesByProjectId(String projectId) {
        return pageDao.selectActiveByProjectId(projectId).stream()
                .map(this::toPageEntity)
                .collect(Collectors.toList());
    }

    // ==================== FTS Search ====================

    @Override
    public List<WikiPageEntity> ftsSearchPages(String projectId, String query, int limit) {
        return pageDao.ftsSearch(projectId, query, limit).stream()
                .map(this::toPageEntity)
                .collect(Collectors.toList());
    }

    @Override
    public void syncFtsPage(String pageId, String projectId, String title, String path, String content, String tags) {
        pageDao.upsertFts(pageId, projectId, title, path, content, tags);
    }

    @Override
    public void deleteFtsByProjectId(String projectId) {
        pageDao.deleteFtsByProjectId(projectId);
    }

    // ==================== Project Counts Update ====================

    @Override
    public void updateProjectCounts(String projectId, int pageCount, int sourceCount, String lastIngestAt) {
        projectDao.updateCounts(projectId, pageCount, sourceCount, lastIngestAt);
    }

    // ==================== Find page path by title ====================

    @Override
    public String findPagePathByTitle(String projectId, String title) {
        return pageDao.selectPathByTitle(projectId, title);
    }

    // ==================== Embedding ====================

    @Override
    public void updateEmbeddingStatus(String pageId, String status, String model) {
        pageDao.updateEmbeddingStatus(pageId, status, model);
    }

    @Override
    public void updateEmbedding(String pageId, byte[] embedding, String status, String model) {
        pageDao.updateEmbedding(pageId, embedding, status, model);
    }

    @Override
    public List<WikiPageEntity> findPendingEmbeddingPages(String projectId, int limit) {
        return pageDao.selectPendingEmbeddingPages(projectId, limit).stream()
                .map(this::toPageEntity)
                .collect(Collectors.toList());
    }

    // ==================== Graph Edges (extended) ====================

    @Override
    public List<WikiGraphEdgeEntity> findGraphEdgesByProjectIdAndEdgeType(String projectId, String edgeType) {
        return graphEdgeDao.selectByProjectIdAndEdgeType(projectId, edgeType).stream()
                .map(po -> WikiGraphEdgeEntity.builder()
                        .id(po.getId())
                        .projectId(po.getProjectId())
                        .sourcePage(po.getSourcePage())
                        .targetPage(po.getTargetPage())
                        .edgeType(po.getEdgeType())
                        .weight(po.getWeight())
                        .createdAt(po.getCreatedAt())
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    public List<WikiGraphEdgeEntity> findNeighborEdges(String projectId, String pagePath) {
        return graphEdgeDao.selectNeighbors(projectId, pagePath).stream()
                .map(po -> WikiGraphEdgeEntity.builder()
                        .id(po.getId())
                        .projectId(po.getProjectId())
                        .sourcePage(po.getSourcePage())
                        .targetPage(po.getTargetPage())
                        .edgeType(po.getEdgeType())
                        .weight(po.getWeight())
                        .createdAt(po.getCreatedAt())
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    public void deleteGraphEdgesByProjectIdAndEdgeType(String projectId, String edgeType) {
        graphEdgeDao.deleteByProjectIdAndEdgeType(projectId, edgeType);
    }

    @Override
    public void saveGraphEdgeBatch(List<WikiGraphEdgeEntity> edges) {
        if (edges == null || edges.isEmpty()) return;
        List<WikiGraphEdgePO> pos = edges.stream().map(edge -> {
            WikiGraphEdgePO po = new WikiGraphEdgePO();
            po.setId(edge.getId());
            po.setProjectId(edge.getProjectId());
            po.setSourcePage(edge.getSourcePage());
            po.setTargetPage(edge.getTargetPage());
            po.setEdgeType(edge.getEdgeType());
            po.setWeight(edge.getWeight());
            po.setCreatedAt(edge.getCreatedAt());
            return po;
        }).collect(Collectors.toList());
        graphEdgeDao.insertBatch(pos);
    }

    // ==================== 转换方法 ====================

    private WikiProjectPO toProjectPO(WikiProjectEntity entity) {
        WikiProjectPO po = new WikiProjectPO();
        po.setId(entity.getId());
        po.setName(entity.getName());
        po.setDescription(entity.getDescription());
        po.setStatus(entity.getStatus());
        po.setSchemaText(entity.getSchemaText());
        po.setWikiDir(entity.getWikiDir());
        po.setIngestModel(entity.getIngestModel());
        po.setChatModel(entity.getChatModel());
        po.setIngestChannelId(entity.getIngestChannelId());
        po.setChatChannelId(entity.getChatChannelId());
        po.setMcpEnabled(entity.getMcpEnabled());
        po.setSourceCount(entity.getSourceCount());
        po.setPageCount(entity.getPageCount());
        po.setLastIngestAt(entity.getLastIngestAt());
        po.setLastLintAt(entity.getLastLintAt());
        po.setCreatedAt(entity.getCreatedAt());
        po.setUpdatedAt(entity.getUpdatedAt());
        return po;
    }

    private WikiProjectEntity toProjectEntity(WikiProjectPO po) {
        return WikiProjectEntity.builder()
                .id(po.getId())
                .name(po.getName())
                .description(po.getDescription())
                .status(po.getStatus())
                .schemaText(po.getSchemaText())
                .wikiDir(po.getWikiDir())
                .ingestModel(po.getIngestModel())
                .chatModel(po.getChatModel())
                .ingestChannelId(po.getIngestChannelId())
                .chatChannelId(po.getChatChannelId())
                .mcpEnabled(po.getMcpEnabled())
                .sourceCount(po.getSourceCount())
                .pageCount(po.getPageCount())
                .lastIngestAt(po.getLastIngestAt())
                .lastLintAt(po.getLastLintAt())
                .createdAt(po.getCreatedAt())
                .updatedAt(po.getUpdatedAt())
                .build();
    }

    private WikiPagePO toPagePO(WikiPageEntity entity) {
        WikiPagePO po = new WikiPagePO();
        po.setId(entity.getId());
        po.setProjectId(entity.getProjectId());
        po.setPath(entity.getPath());
        po.setTitle(entity.getTitle());
        po.setPageType(entity.getPageType());
        po.setContentHash(entity.getContentHash());
        po.setTokenCount(entity.getTokenCount());
        po.setWikilinks(entity.getWikilinks());
        po.setFrontmatter(entity.getFrontmatter());
        po.setTags(entity.getTags());
        po.setStatus(entity.getStatus());
        po.setContent(entity.getContent());
        po.setCreatedAt(entity.getCreatedAt());
        po.setUpdatedAt(entity.getUpdatedAt());
        po.setEmbeddingStatus(entity.getEmbeddingStatus());
        po.setEmbeddingModel(entity.getEmbeddingModel());
        return po;
    }

    private WikiPageEntity toPageEntity(WikiPagePO po) {
        return WikiPageEntity.builder()
                .id(po.getId())
                .projectId(po.getProjectId())
                .path(po.getPath())
                .title(po.getTitle())
                .pageType(po.getPageType())
                .contentHash(po.getContentHash())
                .tokenCount(po.getTokenCount())
                .wikilinks(po.getWikilinks())
                .frontmatter(po.getFrontmatter())
                .tags(po.getTags())
                .status(po.getStatus())
                .content(po.getContent())
                .createdAt(po.getCreatedAt())
                .updatedAt(po.getUpdatedAt())
                .embeddingStatus(po.getEmbeddingStatus())
                .embeddingModel(po.getEmbeddingModel())
                .embedding(po.getEmbedding())
                .build();
    }

    private WikiSourcePO toSourcePO(WikiSourceEntity entity) {
        WikiSourcePO po = new WikiSourcePO();
        po.setId(entity.getId());
        po.setProjectId(entity.getProjectId());
        po.setSourceType(entity.getSourceType());
        po.setFilename(entity.getFilename());
        po.setFilePath(entity.getFilePath());
        po.setSourceUrl(entity.getSourceUrl());
        po.setContentHash(entity.getContentHash());
        po.setFileSize(entity.getFileSize());
        po.setStatus(entity.getStatus());
        po.setPageCount(entity.getPageCount());
        po.setErrorMessage(entity.getErrorMessage());
        po.setCreatedAt(entity.getCreatedAt());
        po.setIngestedAt(entity.getIngestedAt());
        po.setContent(entity.getContent());
        return po;
    }

    private WikiSourceEntity toSourceEntity(WikiSourcePO po) {
        return WikiSourceEntity.builder()
                .id(po.getId())
                .projectId(po.getProjectId())
                .sourceType(po.getSourceType())
                .filename(po.getFilename())
                .filePath(po.getFilePath())
                .sourceUrl(po.getSourceUrl())
                .contentHash(po.getContentHash())
                .fileSize(po.getFileSize())
                .status(po.getStatus())
                .pageCount(po.getPageCount())
                .errorMessage(po.getErrorMessage())
                .createdAt(po.getCreatedAt())
                .ingestedAt(po.getIngestedAt())
                .content(po.getContent())
                .build();
    }
}
