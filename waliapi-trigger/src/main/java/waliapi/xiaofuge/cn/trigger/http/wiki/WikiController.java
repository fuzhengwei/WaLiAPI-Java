package waliapi.xiaofuge.cn.trigger.http.wiki;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import waliapi.xiaofuge.cn.api.dto.*;
import waliapi.xiaofuge.cn.cases.wiki.IWikiServiceCase;

import java.util.List;
import java.util.Map;

/**
 * Wiki HTTP 接口
 *
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/wiki")
public class WikiController {

    private final IWikiServiceCase wikiService;

    public WikiController(IWikiServiceCase wikiService) {
        this.wikiService = wikiService;
    }

    // ==================== 项目管理 ====================

    @GetMapping("/projects")
    public List<WikiProjectDTO> listProjects() {
        return wikiService.listProjects();
    }

    @PostMapping("/projects")
    public WikiProjectDTO createProject(@RequestBody CreateWikiProjectDTO dto) {
        return wikiService.createProject(dto);
    }

    @GetMapping("/projects/{id}")
    public WikiProjectDTO getProject(@PathVariable String id) {
        return wikiService.getProject(id);
    }

    @PatchMapping("/projects/{id}")
    public boolean updateProject(@PathVariable String id, @RequestBody UpdateWikiProjectDTO dto) {
        return wikiService.updateProject(id, dto);
    }

    @DeleteMapping("/projects/{id}")
    public boolean deleteProject(@PathVariable String id) {
        return wikiService.deleteProject(id);
    }

    @GetMapping("/projects/{id}/stats")
    public Map<String, Object> getStats(@PathVariable String id) {
        return wikiService.getStats(id);
    }

    // ==================== 页面管理 ====================

    @GetMapping("/projects/{projectId}/pages")
    public List<WikiPageDTO> listPages(@PathVariable String projectId) {
        return wikiService.listPages(projectId);
    }

    @GetMapping("/projects/{projectId}/pages/{path}")
    public WikiPageDTO getPage(@PathVariable String projectId, @PathVariable String path) {
        return wikiService.getPage(projectId, path);
    }

    @DeleteMapping("/projects/{projectId}/pages/{path}")
    public boolean deletePage(@PathVariable String projectId, @PathVariable String path) {
        return wikiService.deletePage(projectId, path);
    }

    @PutMapping("/projects/{projectId}/pages/{path}")
    public boolean updatePage(@PathVariable String projectId, @PathVariable String path,
                              @RequestBody Map<String, String> body) {
        String content = body.getOrDefault("content", "");
        String title = body.getOrDefault("title", "");
        String tags = body.getOrDefault("tags", "");
        return wikiService.updatePage(projectId, path, content, title, tags);
    }

    // ==================== 来源管理 ====================

    @GetMapping("/projects/{projectId}/sources")
    public List<WikiSourceDTO> listSources(@PathVariable String projectId) {
        return wikiService.listSources(projectId);
    }

    @PostMapping("/projects/{projectId}/sources")
    public Map<String, Object> addSource(@PathVariable String projectId, @RequestBody AddWikiSourceDTO dto) {
        return wikiService.addSource(projectId, dto);
    }

    @DeleteMapping("/projects/{projectId}/sources/{sourceId}")
    public boolean deleteSource(@PathVariable String projectId, @PathVariable String sourceId) {
        return wikiService.deleteSource(projectId, sourceId);
    }

    @PostMapping("/projects/{projectId}/sources/{sourceId}/ingest")
    public Map<String, Object> ingestSource(@PathVariable String projectId, @PathVariable String sourceId) {
        return wikiService.ingestSource(projectId, sourceId);
    }

    @PostMapping("/projects/{projectId}/sources/rescan")
    public Map<String, Object> rescanSources(@PathVariable String projectId) {
        return wikiService.rescanSources(projectId);
    }

    // ==================== Ingest 任务 ====================

    @GetMapping("/projects/{projectId}/tasks")
    public List<Map<String, Object>> listTasks(@PathVariable String projectId) {
        return wikiService.listTasks(projectId);
    }

    @GetMapping("/projects/{projectId}/tasks/{taskId}")
    public Map<String, Object> getTask(@PathVariable String projectId, @PathVariable String taskId) {
        return wikiService.getTask(projectId, taskId);
    }

    @GetMapping("/projects/{projectId}/queue-status")
    public Map<String, Object> getQueueStatus(@PathVariable String projectId) {
        return wikiService.getQueueStatus(projectId);
    }

    // ==================== 搜索 ====================

    @GetMapping("/projects/{projectId}/search")
    public List<WikiSearchResultDTO> search(@PathVariable String projectId,
                                             @RequestParam String q,
                                             @RequestParam(required = false, defaultValue = "10") Integer limit) {
        return wikiService.search(projectId, q, limit);
    }

    // ==================== 问答 ====================

    @PostMapping("/projects/{projectId}/ask")
    public WikiAskResponseDTO ask(@PathVariable String projectId, @RequestBody WikiAskRequestDTO request) {
        return wikiService.ask(projectId, request);
    }

    // ==================== 图谱 ====================

    @GetMapping("/projects/{projectId}/graph")
    public WikiGraphDataDTO getGraph(@PathVariable String projectId) {
        return wikiService.getGraph(projectId);
    }

    // ==================== 标签 ====================

    @GetMapping("/projects/{projectId}/tags")
    public List<WikiTagDTO> getTags(@PathVariable String projectId,
                                    @RequestParam(required = false, defaultValue = "50") Integer limit) {
        return wikiService.getTags(projectId, limit);
    }

    // ==================== 对话历史 ====================

    @GetMapping("/projects/{projectId}/conversations")
    public List<Map<String, String>> getConversations(@PathVariable String projectId) {
        return wikiService.getConversations(projectId);
    }

    @DeleteMapping("/projects/{projectId}/conversations")
    public boolean clearConversations(@PathVariable String projectId) {
        return wikiService.clearConversations(projectId);
    }
}
