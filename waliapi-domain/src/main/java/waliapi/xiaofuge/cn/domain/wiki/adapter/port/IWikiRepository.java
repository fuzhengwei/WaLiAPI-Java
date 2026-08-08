package waliapi.xiaofuge.cn.domain.wiki.adapter.port;

import waliapi.xiaofuge.cn.domain.wiki.model.entity.*;

import java.util.List;
import java.util.Map;

/**
 * Wiki 仓储接口
 * @author xiaofuge bugstack.cn @小傅哥
 */
public interface IWikiRepository {

    // ==================== WikiProject ====================

    void saveProject(WikiProjectEntity entity);

    WikiProjectEntity findProjectById(String id);

    List<WikiProjectEntity> findAllProjects();

    void updateProject(WikiProjectEntity entity);

    void deleteProjectById(String id);

    // ==================== WikiPage ====================

    void savePage(WikiPageEntity entity);

    WikiPageEntity findPageByProjectIdAndPath(String projectId, String path);

    List<WikiPageEntity> findPagesByProjectId(String projectId);

    void upsertPage(String projectId, String path, String title, String pageType,
                    String contentHash, Long tokenCount, String wikilinks,
                    String frontmatter, String tags);

    /**
     * 更新页面内容（用户手动编辑页面时使用）
     */
    void updatePageContent(String projectId, String path, String content, String contentHash,
                           Long tokenCount, String wikilinks);

    /**
     * 增量更新图谱边：删除指定 sourcePage 的旧边，插入新边
     */
    void updateGraphEdgesForPage(String projectId, String sourcePage, List<WikiGraphEdgeEntity> newEdges);

    void deletePage(String projectId, String path);

    // ==================== WikiSource ====================

    void saveSource(WikiSourceEntity entity);

    List<WikiSourceEntity> findSourcesByProjectId(String projectId);

    WikiSourceEntity findSourceById(String id);

    void updateSourceStatus(String sourceId, String status, Integer pageCount, String errorMessage);

    void deleteSourceById(String sourceId);

    // ==================== WikiSession ====================

    void saveSession(String projectId, String role, String content, String sourcesJson, String model);

    List<WikiSessionEntity> findSessionsByProjectId(String projectId);

    boolean clearSessions(String projectId);

    // ==================== WikiIngestTask ====================

    String createTask(String projectId, String sourceId, String taskType);

    void updateTaskStatus(String taskId, String status, Integer progress,
                          Integer doneSteps, Integer totalSteps,
                          String resultJson, String errorMessage);

    List<WikiIngestTaskEntity> findTasksByProjectId(String projectId);

    // ==================== WikiGraphEdge ====================

    void deleteGraphEdgesByProjectId(String projectId);

    void saveGraphEdge(WikiGraphEdgeEntity entity);

    /**
     * 删除指定页面的图谱边（增量更新时用）
     */
    void deleteGraphEdgesBySourcePage(String projectId, String sourcePage);

    List<WikiGraphEdgeEntity> findGraphEdgesByProjectId(String projectId);

    // ==================== Stats ====================

    int countPagesByProjectId(String projectId);

    int countSourcesByProjectIdAndStatus(String projectId, String status);

    int countPendingReviews(String projectId);

    List<Map<String, Object>> countPageTypesByProjectId(String projectId);

    // ==================== Tags ====================

    List<String> findTagsByProjectId(String projectId);

    // ==================== Page Search ====================

    List<WikiPageEntity> searchPagesByTitleOrPath(String projectId, String pattern, int limit);

    List<WikiPageEntity> findActivePagesByProjectId(String projectId);

    // ==================== Project Counts Update ====================

    void updateProjectCounts(String projectId, int pageCount, int sourceCount, String lastIngestAt);

    // ==================== Find page path by title ====================

    String findPagePathByTitle(String projectId, String title);
}
