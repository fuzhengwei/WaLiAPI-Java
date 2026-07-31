package waliapi.xiaofuge.cn.api;

import waliapi.xiaofuge.cn.api.dto.*;

import java.util.List;
import java.util.Map;

// KbTagDTO is included via the wildcard import above

/**
 * 知识库服务接口
 * 提供知识库CRUD、文档管理、RAG问答等功能
 */
public interface IKbService {

    // ==================== 知识库CRUD ====================

    /** 创建知识库 */
    KbKnowledgeBaseDTO createKb(CreateKbDTO dto);

    /** 获取知识库详情 */
    KbKnowledgeBaseDTO getKb(String id);

    /** 获取知识库列表 */
    List<KbKnowledgeBaseDTO> listKbs();

    /** 更新知识库 */
    boolean updateKb(String id, KbKnowledgeBaseDTO dto);

    /** 删除知识库 */
    boolean deleteKb(String id);

    // ==================== 文档管理 ====================

    /** 上传文档到知识库 */
    KbDocumentDTO uploadDoc(String kbId, UploadDocDTO dto);

    /** 获取文档详情 */
    KbDocumentDTO getDoc(String kbId, String docId);

    /** 获取知识库的文档列表 */
    List<KbDocumentDTO> listDocs(String kbId);

    /** 删除文档 */
    boolean deleteDoc(String kbId, String docId);

    // ==================== RAG问答 ====================

    /** RAG 问答 */
    KbAskResponseDTO ask(String kbId, KbAskRequestDTO request);

    /** 深度研究 */
    KbAskResponseDTO deepResearch(String kbId, KbAskRequestDTO request);

    // ==================== 任务 ====================

    /** 获取任务状态 */
    Map<String, Object> getTask(String kbId, String taskId);

    // ==================== 对话历史 ====================

    /** 获取对话历史 */
    List<Map<String, String>> getConversations(String kbId);

    // ==================== 扩展操作 ====================

    /** 知识库搜索 */
    List<KbSearchResultDTO> searchKb(String kbId, KbSearchRequestDTO request);

    /** 知识库统计信息 */
    KbStatsDTO getKbStats(String kbId);

    /** 清空对话历史 */
    boolean clearConversations(String kbId);

    /** 重新索引文档 */
    boolean reindexDocument(String kbId, String docId);

    // ==================== 索引管理 ====================

    /** 构建索引 */
    Map<String, Object> buildIndex(String kbId);

    /** 获取索引状态 */
    Map<String, String> getIndexStatus(String kbId);

    /** 删除索引 */
    Map<String, Object> dropIndex(String kbId);

    // ==================== 来源管理 ====================

    /** 获取来源列表 */
    List<Map<String, String>> listSources(String kbId);

    /** 导入来源 */
    Map<String, Object> importSource(String kbId, ImportSourceDTO dto);

    /** 删除来源 */
    boolean deleteSource(String kbId, String sourceId);

    // ==================== 标签管理 ====================

    /** 获取知识库标签（基于分块内容词频分析） */
    List<KbTagDTO> getTags(String kbId, Integer limit);

    /** 刷新知识库标签（重新提取并持久化到 tags 字段） */
    List<KbTagDTO> refreshTags(String kbId, Integer limit);
}
