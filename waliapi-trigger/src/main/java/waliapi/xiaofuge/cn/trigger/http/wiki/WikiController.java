package waliapi.xiaofuge.cn.trigger.http.wiki;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import waliapi.xiaofuge.cn.api.dto.*;
import waliapi.xiaofuge.cn.cases.wiki.IWikiServiceCase;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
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

    // ==================== 文件上传 ====================

    @PostMapping("/projects/{projectId}/upload")
    public Map<String, Object> uploadFile(@PathVariable String projectId,
                                          @RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            throw new RuntimeException("文件为空");
        }
        String filename = file.getOriginalFilename();
        String content;
        try {
            content = new String(file.getBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("读取文件失败: " + e.getMessage());
        }
        AddWikiSourceDTO dto = new AddWikiSourceDTO();
        dto.setSourceType("file");
        dto.setFilename(filename);
        dto.setContent(content);
        Map<String, Object> result = wikiService.addSource(projectId, dto);
        return result;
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
                                             @RequestParam(required = false, defaultValue = "10") Integer limit,
                                             @RequestParam(required = false, defaultValue = "keyword") String mode) {
        return wikiService.search(projectId, q, limit, mode);
    }

    // ==================== 问答 ====================

    @PostMapping("/projects/{projectId}/ask")
    public WikiAskResponseDTO ask(@PathVariable String projectId, @RequestBody WikiAskRequestDTO request) {
        return wikiService.ask(projectId, request);
    }

    // ==================== 图谱 ====================

    @GetMapping("/projects/{projectId}/graph")
    public WikiGraphDataDTO getGraph(@PathVariable String projectId,
                                      @RequestParam(required = false) String edgeType) {
        return wikiService.getGraph(projectId, edgeType);
    }

    @GetMapping("/projects/{projectId}/graph/subgraph")
    public WikiGraphDataDTO getSubGraph(@PathVariable String projectId,
                                         @RequestParam String center,
                                         @RequestParam(required = false, defaultValue = "1") int depth) {
        return wikiService.getSubGraph(projectId, center, depth);
    }

    @GetMapping("/projects/{projectId}/graph/stats")
    public Map<String, Object> getGraphStats(@PathVariable String projectId) {
        return wikiService.getGraphStats(projectId);
    }

    @PostMapping("/projects/{projectId}/graph/rebuild")
    public Map<String, Object> rebuildGraph(@PathVariable String projectId) {
        return wikiService.rebuildGraph(projectId);
    }

    @GetMapping("/projects/{projectId}/graph/insights")
    public Map<String, Object> getGraphInsights(@PathVariable String projectId) {
        return wikiService.getGraphInsights(projectId);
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
