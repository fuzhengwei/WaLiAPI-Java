package waliapi.xiaofuge.cn.api;

import waliapi.xiaofuge.cn.api.dto.*;

import java.util.List;
import java.util.Map;

/**
 * Wiki 服务接口
 * @author xiaofuge bugstack.cn @小傅哥
 */
public interface IWikiService {

    // ==================== 项目管理 ====================

    WikiProjectDTO createProject(CreateWikiProjectDTO dto);

    WikiProjectDTO getProject(String id);

    List<WikiProjectDTO> listProjects();

    boolean updateProject(String id, UpdateWikiProjectDTO dto);

    boolean deleteProject(String id);

    // ==================== 页面管理 ====================

    WikiPageDTO getPage(String projectId, String path);

    List<WikiPageDTO> listPages(String projectId);

    boolean deletePage(String projectId, String path);

    /**
     * 更新页面内容（手动编辑）
     */
    boolean updatePage(String projectId, String path, String content, String title, String tags);

    // ==================== 来源管理 ====================

    List<WikiSourceDTO> listSources(String projectId);

    Map<String, Object> addSource(String projectId, AddWikiSourceDTO dto);

    boolean deleteSource(String projectId, String sourceId);

    Map<String, Object> ingestSource(String projectId, String sourceId);

    /**
     * 批量重新扫描所有来源
     */
    Map<String, Object> rescanSources(String projectId);

    /**
     * 获取摄入队列状态
     */
    Map<String, Object> getQueueStatus(String projectId);

    // ==================== Ingest 任务 ====================

    Map<String, Object> getTask(String projectId, String taskId);

    List<Map<String, Object>> listTasks(String projectId);

    // ==================== 搜索 ====================

    List<WikiSearchResultDTO> search(String projectId, String query, Integer limit);

    // ==================== 问答 ====================

    WikiAskResponseDTO ask(String projectId, WikiAskRequestDTO request);

    // ==================== 图谱 ====================

    WikiGraphDataDTO getGraph(String projectId);

    // ==================== 标签 ====================

    List<WikiTagDTO> getTags(String projectId, Integer limit);

    // ==================== 统计 ====================

    Map<String, Object> getStats(String projectId);

    // ==================== 对话历史 ====================

    List<Map<String, String>> getConversations(String projectId);

    boolean clearConversations(String projectId);
}
