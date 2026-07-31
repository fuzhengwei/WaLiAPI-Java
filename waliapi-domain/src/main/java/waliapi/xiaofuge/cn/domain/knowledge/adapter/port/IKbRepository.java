package waliapi.xiaofuge.cn.domain.knowledge.adapter.port;

import waliapi.xiaofuge.cn.domain.knowledge.model.entity.KbChunkEntity;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.KbDocumentEntity;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.KbKnowledgeBaseEntity;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.KbStatsEntity;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.KbTaskEntity;

import java.util.List;
import java.util.Map;

/**
 * 知识库仓储接口
 * 定义知识库模块所有数据访问的端口，由 Infrastructure 层实现
 */
public interface IKbRepository {

    // ==================== KbKnowledgeBase ====================

    /** 保存知识库 */
    void saveKb(KbKnowledgeBaseEntity entity);

    /** 根据ID查询知识库 */
    KbKnowledgeBaseEntity findKbById(String id);

    /** 查询所有知识库 */
    List<KbKnowledgeBaseEntity> findAllKb();

    /** 更新知识库 */
    void updateKb(KbKnowledgeBaseEntity entity);

    /** 根据ID删除知识库 */
    void deleteKbById(String id);

    // ==================== KbDocument ====================

    /** 保存文档 */
    void saveDoc(KbDocumentEntity entity);

    /** 更新文档（含 chunkCount、totalTokens、status 等） */
    void updateDoc(KbDocumentEntity entity);

    /** 根据ID查询文档 */
    KbDocumentEntity findDocById(String id);

    /** 根据知识库ID查询文档列表 */
    List<KbDocumentEntity> findDocByKbId(String kbId);

    /** 根据ID删除文档 */
    void deleteDocById(String docId);

    /** 更新文档状态 */
    void updateDocStatus(String docId, String status, String errorMessage);

    // ==================== KbChunk ====================

    /** 保存单个分块 */
    void saveChunk(KbChunkEntity entity);

    /** 根据知识库ID查询所有分块 */
    List<KbChunkEntity> findChunkByKbId(String kbId);

    /** 根据文档ID查询分块列表 */
    List<KbChunkEntity> findChunkByDocId(String docId);

    /** 更新分块的 embedding */
    void updateChunkEmbedding(String chunkId, byte[] embedding);

    /** 根据文档ID删除所有分块 */
    void deleteChunkByDocId(String docId);

    /** 批量保存分块 */
    void saveChunkBatch(List<KbChunkEntity> entities);

    // ==================== KbTask ====================

    /** 保存任务 */
    void saveTask(KbTaskEntity entity);

    /** 更新任务（含 status、progress、completedAt 等） */
    void updateTask(KbTaskEntity entity);

    /** 根据ID查询任务 */
    KbTaskEntity findTaskById(String id);

    /** 根据知识库ID查询任务列表 */
    List<KbTaskEntity> findTaskByKbId(String kbId);

    /** 更新任务进度 */
    void updateTaskProgress(String taskId, int doneItems, int progress);

    /** 更新任务状态 */
    void updateTaskStatus(String taskId, String status, String errorMessage);

    // ==================== KbConversation ====================

    /** 保存对话记录 */
    void saveConversation(String kbId, String role, String content);

    /** 根据知识库ID查询对话历史 */
    List<Map<String, String>> findByKbIdConversation(String kbId);

    // ==================== KbSource ====================

    /** 保存来源记录 */
    void saveSource(String kbId, String docId, String chunkId, String source);

    /** 根据知识库ID查询来源列表 */
    List<Map<String, String>> findByKbIdSource(String kbId);

    // ==================== KbIndexMeta ====================

    /** 插入或更新索引元数据 */
    void upsertIndexMeta(String kbId, String key, String value);

    /** 根据知识库ID查询索引元数据 */
    Map<String, String> findIndexMetaByKbId(String kbId);

    // ==================== Extended Operations ====================

    /** 知识库统计信息 */
    KbStatsEntity getKbStats(String kbId);

    /** 清空知识库对话历史 */
    boolean clearConversations(String kbId);

    /** 重新索引文档（删除旧分块并重置文档状态） */
    boolean reindexDocument(String kbId, String docId);

    /** FULLTEXT 关键词搜索 */
    List<KbChunkEntity> fulltextSearch(String kbId, String query, int limit);

    /** 随机采样分块内容（用于标签词频分析） */
    List<String> sampleChunkContents(String kbId, int limit);
}
