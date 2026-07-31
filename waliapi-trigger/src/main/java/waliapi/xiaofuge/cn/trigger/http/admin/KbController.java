package waliapi.xiaofuge.cn.trigger.http.admin;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import waliapi.xiaofuge.cn.api.IKbService;
import waliapi.xiaofuge.cn.api.dto.*;
import waliapi.xiaofuge.cn.api.response.Response;

import java.util.List;
import java.util.Map;

/**
 * 知识库管理 API
 * 提供知识库CRUD、文档管理、RAG问答等接口
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/kb")
public class KbController {

    private final IKbService kbService;

    public KbController(IKbService kbService) {
        this.kbService = kbService;
    }

    // ==================== 知识库CRUD ====================

    /** 创建知识库 */
    @PostMapping
    public Response<KbKnowledgeBaseDTO> createKb(@RequestBody CreateKbDTO dto) {
        return Response.<KbKnowledgeBaseDTO>builder()
                .code("0000").info("成功")
                .data(kbService.createKb(dto))
                .build();
    }

    /** 获取知识库列表 */
    @GetMapping
    public Response<List<KbKnowledgeBaseDTO>> listKbs() {
        return Response.<List<KbKnowledgeBaseDTO>>builder()
                .code("0000").info("成功")
                .data(kbService.listKbs())
                .build();
    }

    /** 获取知识库详情 */
    @GetMapping("/{id}")
    public Response<KbKnowledgeBaseDTO> getKb(@PathVariable String id) {
        return Response.<KbKnowledgeBaseDTO>builder()
                .code("0000").info("成功")
                .data(kbService.getKb(id))
                .build();
    }

    /** 更新知识库 */
    @PutMapping("/{id}")
    public Response<Boolean> updateKb(@PathVariable String id, @RequestBody KbKnowledgeBaseDTO dto) {
        return Response.<Boolean>builder()
                .code("0000").info("成功")
                .data(kbService.updateKb(id, dto))
                .build();
    }

    /** 删除知识库 */
    @DeleteMapping("/{id}")
    public Response<Boolean> deleteKb(@PathVariable String id) {
        return Response.<Boolean>builder()
                .code("0000").info("成功")
                .data(kbService.deleteKb(id))
                .build();
    }

    // ==================== 文档管理 ====================

    /** 上传文档到知识库 */
    @PostMapping("/{id}/documents")
    public Response<KbDocumentDTO> uploadDoc(@PathVariable String id, @RequestBody UploadDocDTO dto) {
        return Response.<KbDocumentDTO>builder()
                .code("0000").info("成功")
                .data(kbService.uploadDoc(id, dto))
                .build();
    }

    /** 获取知识库的文档列表 */
    @GetMapping("/{id}/documents")
    public Response<List<KbDocumentDTO>> listDocs(@PathVariable String id) {
        return Response.<List<KbDocumentDTO>>builder()
                .code("0000").info("成功")
                .data(kbService.listDocs(id))
                .build();
    }

    /** 删除文档 */
    @DeleteMapping("/{id}/documents/{docId}")
    public Response<Boolean> deleteDoc(@PathVariable String id, @PathVariable String docId) {
        return Response.<Boolean>builder()
                .code("0000").info("成功")
                .data(kbService.deleteDoc(id, docId))
                .build();
    }

    // ==================== RAG问答 ====================

    /** RAG 问答 */
    @PostMapping("/{id}/ask")
    public Response<KbAskResponseDTO> ask(@PathVariable String id, @RequestBody KbAskRequestDTO request) {
        if (request.getKbId() == null) {
            request.setKbId(id);
        }
        return Response.<KbAskResponseDTO>builder()
                .code("0000").info("成功")
                .data(kbService.ask(id, request))
                .build();
    }

    /** 深度研究 */
    @PostMapping("/{id}/deep-research")
    public Response<KbAskResponseDTO> deepResearch(@PathVariable String id, @RequestBody KbAskRequestDTO request) {
        if (request.getKbId() == null) {
            request.setKbId(id);
        }
        return Response.<KbAskResponseDTO>builder()
                .code("0000").info("成功")
                .data(kbService.deepResearch(id, request))
                .build();
    }

    // ==================== 对话历史 ====================

    /** 获取对话历史 */
    @GetMapping("/{id}/conversations")
    public Response<List<Map<String, String>>> getConversations(@PathVariable String id) {
        return Response.<List<Map<String, String>>>builder()
                .code("0000").info("成功")
                .data(kbService.getConversations(id))
                .build();
    }

    // ==================== 任务 ====================

    /** 获取任务状态 */
    @GetMapping("/{id}/tasks/{taskId}")
    public Response<Map<String, Object>> getTask(@PathVariable String id, @PathVariable String taskId) {
        return Response.<Map<String, Object>>builder()
                .code("0000").info("成功")
                .data(kbService.getTask(id, taskId))
                .build();
    }

    // ==================== 搜索 ====================

    /** 知识库搜索 */
    @PostMapping("/{id}/search")
    public Response<List<KbSearchResultDTO>> search(@PathVariable String id, @RequestBody KbSearchRequestDTO request) {
        return Response.<List<KbSearchResultDTO>>builder()
                .code("0000").info("成功")
                .data(kbService.searchKb(id, request))
                .build();
    }

    // ==================== 统计 ====================

    /** 知识库统计信息 */
    @GetMapping("/{id}/stats")
    public Response<KbStatsDTO> getKbStats(@PathVariable String id) {
        return Response.<KbStatsDTO>builder()
                .code("0000").info("成功")
                .data(kbService.getKbStats(id))
                .build();
    }

    // ==================== 对话管理 ====================

    /** 清空对话历史 */
    @DeleteMapping("/{id}/conversations")
    public Response<Boolean> clearConversations(@PathVariable String id) {
        return Response.<Boolean>builder()
                .code("0000").info("成功")
                .data(kbService.clearConversations(id))
                .build();
    }

    // ==================== 文档重索引 ====================

    /** 重新索引文档 */
    @PostMapping("/{id}/documents/{docId}/reindex")
    public Response<Boolean> reindexDocument(@PathVariable String id, @PathVariable String docId) {
        return Response.<Boolean>builder()
                .code("0000").info("成功")
                .data(kbService.reindexDocument(id, docId))
                .build();
    }

    // ==================== 文档详情 ====================

    /** 获取单个文档详情 */
    @GetMapping("/{id}/documents/{docId}")
    public Response<KbDocumentDTO> getDocument(@PathVariable String id, @PathVariable String docId) {
        return Response.<KbDocumentDTO>builder()
                .code("0000").info("成功")
                .data(kbService.getDoc(id, docId))
                .build();
    }

    // ==================== 索引管理 ====================

    /** 获取索引状态 */
    @GetMapping("/{id}/index")
    public Response<Map<String, String>> getIndexStatus(@PathVariable String id) {
        return Response.<Map<String, String>>builder()
                .code("0000").info("成功")
                .data(kbService.getIndexStatus(id))
                .build();
    }

    /** 构建索引 */
    @PostMapping("/{id}/index")
    public Response<Map<String, Object>> buildIndex(@PathVariable String id) {
        return Response.<Map<String, Object>>builder()
                .code("0000").info("成功")
                .data(kbService.buildIndex(id))
                .build();
    }

    /** 删除索引 */
    @DeleteMapping("/{id}/index")
    public Response<Map<String, Object>> dropIndex(@PathVariable String id) {
        return Response.<Map<String, Object>>builder()
                .code("0000").info("成功")
                .data(kbService.dropIndex(id))
                .build();
    }

    // ==================== 来源管理 ====================

    /** 获取来源列表 */
    @GetMapping("/{id}/sources")
    public Response<List<Map<String, String>>> listSources(@PathVariable String id) {
        return Response.<List<Map<String, String>>>builder()
                .code("0000").info("成功")
                .data(kbService.listSources(id))
                .build();
    }

    /** 导入来源 */
    @PostMapping("/{id}/sources")
    public Response<Map<String, Object>> importSource(@PathVariable String id, @RequestBody ImportSourceDTO dto) {
        return Response.<Map<String, Object>>builder()
                .code("0000").info("成功")
                .data(kbService.importSource(id, dto))
                .build();
    }

    /** 删除来源 */
    @DeleteMapping("/{id}/sources/{sourceId}")
    public Response<Boolean> deleteSource(@PathVariable String id, @PathVariable String sourceId) {
        return Response.<Boolean>builder()
                .code("0000").info("成功")
                .data(kbService.deleteSource(id, sourceId))
                .build();
    }

    // ==================== 标签管理 ====================

    /** 获取知识库标签（基于分块内容词频分析） */
    @GetMapping("/{id}/tags")
    public Response<List<KbTagDTO>> getTags(
            @PathVariable String id,
            @RequestParam(value = "limit", required = false) Integer limit) {
        return Response.<List<KbTagDTO>>builder()
                .code("0000").info("成功")
                .data(kbService.getTags(id, limit))
                .build();
    }

    /** 刷新知识库标签（重新提取并持久化） */
    @PostMapping("/{id}/tags/refresh")
    public Response<List<KbTagDTO>> refreshTags(
            @PathVariable String id,
            @RequestParam(value = "limit", required = false) Integer limit) {
        return Response.<List<KbTagDTO>>builder()
                .code("0000").info("成功")
                .data(kbService.refreshTags(id, limit))
                .build();
    }
}
