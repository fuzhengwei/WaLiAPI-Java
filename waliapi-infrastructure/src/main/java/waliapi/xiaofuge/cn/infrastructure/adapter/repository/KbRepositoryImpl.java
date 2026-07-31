package waliapi.xiaofuge.cn.infrastructure.adapter.repository;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import waliapi.xiaofuge.cn.domain.knowledge.adapter.port.IKbRepository;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.KbChunkEntity;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.KbDocumentEntity;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.KbKnowledgeBaseEntity;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.KbStatsEntity;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.KbTaskEntity;
import waliapi.xiaofuge.cn.infrastructure.dao.*;
import waliapi.xiaofuge.cn.infrastructure.dao.po.*;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 知识库仓储实现
 * 实现 IKbRepository 接口，注入各 DAO 完成数据访问
 */
@Slf4j
@Repository
public class KbRepositoryImpl implements IKbRepository {

    private final IKbKnowledgeBaseDao kbDao;
    private final IKbDocumentDao docDao;
    private final IKbChunkDao chunkDao;
    private final IKbTaskDao taskDao;
    private final IKbConversationDao conversationDao;
    private final IKbSourceDao sourceDao;
    private final IKbIndexMetaDao indexMetaDao;

    public KbRepositoryImpl(IKbKnowledgeBaseDao kbDao,
                            IKbDocumentDao docDao,
                            IKbChunkDao chunkDao,
                            IKbTaskDao taskDao,
                            IKbConversationDao conversationDao,
                            IKbSourceDao sourceDao,
                            IKbIndexMetaDao indexMetaDao) {
        this.kbDao = kbDao;
        this.docDao = docDao;
        this.chunkDao = chunkDao;
        this.taskDao = taskDao;
        this.conversationDao = conversationDao;
        this.sourceDao = sourceDao;
        this.indexMetaDao = indexMetaDao;
    }

    // ==================== KbKnowledgeBase ====================

    @Override
    public void saveKb(KbKnowledgeBaseEntity entity) {
        KbKnowledgeBasePO po = toKbPO(entity);
        if (po.getId() == null || po.getId().isEmpty()) {
            po.setId(UUID.randomUUID().toString());
        }
        String now = OffsetDateTime.now().toString();
        if (po.getCreatedAt() == null) po.setCreatedAt(now);
        if (po.getUpdatedAt() == null) po.setUpdatedAt(now);
        if (po.getStatus() == null) po.setStatus(1);
        if (po.getIndexStatus() == null) po.setIndexStatus("none");
        kbDao.insert(po);
        entity.setId(po.getId());
    }

    @Override
    public KbKnowledgeBaseEntity findKbById(String id) {
        KbKnowledgeBasePO po = kbDao.findById(id);
        return po != null ? toKbEntity(po) : null;
    }

    @Override
    public List<KbKnowledgeBaseEntity> findAllKb() {
        return kbDao.findAll().stream().map(this::toKbEntity).collect(Collectors.toList());
    }

    @Override
    public void updateKb(KbKnowledgeBaseEntity entity) {
        entity.setUpdatedAt(OffsetDateTime.now().toString());
        kbDao.update(toKbPO(entity));
    }

    @Override
    public void deleteKbById(String id) {
        chunkDao.deleteByKbId(id);
        docDao.deleteByKbId(id);
        kbDao.deleteById(id);
    }

    // ==================== KbDocument ====================

    @Override
    public void saveDoc(KbDocumentEntity entity) {
        KbDocumentPO po = toDocPO(entity);
        if (po.getId() == null || po.getId().isEmpty()) {
            po.setId(UUID.randomUUID().toString());
        }
        String now = OffsetDateTime.now().toString();
        if (po.getCreatedAt() == null) po.setCreatedAt(now);
        if (po.getUpdatedAt() == null) po.setUpdatedAt(now);
        docDao.insert(po);
        entity.setId(po.getId());
    }

    @Override
    public void updateDoc(KbDocumentEntity entity) {
        KbDocumentPO po = toDocPO(entity);
        if (po.getUpdatedAt() == null) po.setUpdatedAt(OffsetDateTime.now().toString());
        docDao.update(po);
    }

    @Override
    public KbDocumentEntity findDocById(String id) {
        KbDocumentPO po = docDao.findById(id);
        return po != null ? toDocEntity(po) : null;
    }

    @Override
    public List<KbDocumentEntity> findDocByKbId(String kbId) {
        return docDao.findByKbId(kbId).stream().map(this::toDocEntity).collect(Collectors.toList());
    }

    @Override
    public void deleteDocById(String docId) {
        chunkDao.deleteByDocId(docId);
        docDao.deleteById(docId);
    }

    @Override
    public void updateDocStatus(String docId, String status, String errorMessage) {
        docDao.updateStatus(docId, status, errorMessage);
    }

    // ==================== KbChunk ====================

    @Override
    public void saveChunk(KbChunkEntity entity) {
        KbChunkPO po = toChunkPO(entity);
        if (po.getId() == null || po.getId().isEmpty()) {
            po.setId(UUID.randomUUID().toString());
        }
        if (po.getCreatedAt() == null) po.setCreatedAt(OffsetDateTime.now().toString());
        chunkDao.insert(po);
        entity.setId(po.getId());
    }

    @Override
    public List<KbChunkEntity> findChunkByKbId(String kbId) {
        return chunkDao.findByKbId(kbId).stream().map(this::toChunkEntity).collect(Collectors.toList());
    }

    @Override
    public List<KbChunkEntity> findChunkByDocId(String docId) {
        return chunkDao.findByDocId(docId).stream().map(this::toChunkEntity).collect(Collectors.toList());
    }

    @Override
    public void updateChunkEmbedding(String chunkId, byte[] embedding) {
        chunkDao.updateEmbedding(chunkId, embedding);
    }

    @Override
    public void deleteChunkByDocId(String docId) {
        chunkDao.deleteByDocId(docId);
    }

    @Override
    public void saveChunkBatch(List<KbChunkEntity> entities) {
        if (entities == null || entities.isEmpty()) return;
        List<KbChunkPO> list = entities.stream().map(this::toChunkPO).collect(Collectors.toList());
        for (KbChunkPO po : list) {
            if (po.getId() == null || po.getId().isEmpty()) {
                po.setId(UUID.randomUUID().toString());
            }
            if (po.getCreatedAt() == null) po.setCreatedAt(OffsetDateTime.now().toString());
        }
        chunkDao.insertBatch(list);
    }

    // ==================== KbTask ====================

    @Override
    public void saveTask(KbTaskEntity entity) {
        KbTaskPO po = toTaskPO(entity);
        if (po.getId() == null || po.getId().isEmpty()) {
            po.setId(UUID.randomUUID().toString());
        }
        if (po.getCreatedAt() == null) po.setCreatedAt(OffsetDateTime.now().toString());
        taskDao.insert(po);
        entity.setId(po.getId());
    }

    @Override
    public void updateTask(KbTaskEntity entity) {
        KbTaskPO po = toTaskPO(entity);
        taskDao.update(po);
    }

    @Override
    public KbTaskEntity findTaskById(String id) {
        KbTaskPO po = taskDao.findById(id);
        return po != null ? toTaskEntity(po) : null;
    }

    @Override
    public List<KbTaskEntity> findTaskByKbId(String kbId) {
        return taskDao.findByKbId(kbId).stream().map(this::toTaskEntity).collect(Collectors.toList());
    }

    @Override
    public void updateTaskProgress(String taskId, int doneItems, int progress) {
        taskDao.updateProgress(taskId, doneItems, progress);
    }

    @Override
    public void updateTaskStatus(String taskId, String status, String errorMessage) {
        taskDao.updateStatus(taskId, status, errorMessage);
    }

    // ==================== KbConversation ====================

    @Override
    public void saveConversation(String kbId, String role, String content) {
        KbConversationPO po = new KbConversationPO();
        po.setId(UUID.randomUUID().toString());
        po.setKbId(kbId);
        po.setRole(role);
        po.setContent(content);
        po.setCreatedAt(OffsetDateTime.now().toString());
        conversationDao.insert(po);
    }

    @Override
    public List<Map<String, String>> findByKbIdConversation(String kbId) {
        return conversationDao.findByKbId(kbId).stream()
                .map(po -> {
                    Map<String, String> map = new HashMap<>();
                    map.put("role", po.getRole());
                    map.put("content", po.getContent());
                    map.put("createdAt", po.getCreatedAt());
                    return map;
                })
                .collect(Collectors.toList());
    }

    // ==================== KbSource ====================

    @Override
    public void saveSource(String kbId, String docId, String chunkId, String source) {
        KbSourcePO po = new KbSourcePO();
        po.setId(UUID.randomUUID().toString());
        po.setKbId(kbId);
        po.setSourceType(source);
        po.setStatus("pending");
        String now = OffsetDateTime.now().toString();
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        sourceDao.insert(po);
    }

    @Override
    public List<Map<String, String>> findByKbIdSource(String kbId) {
        return sourceDao.findByKbId(kbId).stream()
                .map(po -> {
                    Map<String, String> map = new HashMap<>();
                    map.put("id", po.getId());
                    map.put("sourceType", po.getSourceType());
                    map.put("sourceUrl", po.getSourceUrl());
                    map.put("sourcePath", po.getSourcePath());
                    map.put("status", po.getStatus());
                    map.put("fileCount", String.valueOf(po.getFileCount()));
                    return map;
                })
                .collect(Collectors.toList());
    }

    // ==================== KbIndexMeta ====================

    @Override
    public void upsertIndexMeta(String kbId, String key, String value) {
        KbIndexMetaPO existing = indexMetaDao.findByKbId(kbId);
        KbIndexMetaPO po = existing != null ? existing : new KbIndexMetaPO();
        po.setKbId(kbId);
        switch (key) {
            case "index_type":
                po.setIndexType(value);
                break;
            case "embedding_dim":
                po.setEmbeddingDim(Integer.parseInt(value));
                break;
            case "chunk_count":
                po.setChunkCount(Integer.parseInt(value));
                break;
            case "index_path":
                po.setIndexPath(value);
                break;
            case "built_at":
                po.setBuiltAt(value);
                break;
            case "status":
                po.setStatus(value);
                break;
            default:
                break;
        }
        if (po.getIndexType() == null) po.setIndexType("hnsw");
        if (po.getStatus() == null) po.setStatus("none");
        indexMetaDao.upsert(po);
    }

    @Override
    public Map<String, String> findIndexMetaByKbId(String kbId) {
        KbIndexMetaPO po = indexMetaDao.findByKbId(kbId);
        if (po == null) return new HashMap<>();
        Map<String, String> map = new HashMap<>();
        map.put("indexType", po.getIndexType());
        map.put("embeddingDim", String.valueOf(po.getEmbeddingDim()));
        map.put("dimension", String.valueOf(po.getEmbeddingDim()));
        map.put("chunkCount", String.valueOf(po.getChunkCount()));
        map.put("vectorCount", String.valueOf(po.getChunkCount()));
        map.put("indexPath", po.getIndexPath());
        map.put("builtAt", po.getBuiltAt());
        map.put("status", po.getStatus());
        return map;
    }

    // ==================== Extended Operations ====================

    @Override
    public KbStatsEntity getKbStats(String kbId) {
        KbKnowledgeBasePO kb = kbDao.findById(kbId);
        if (kb == null) return null;

        List<KbDocumentPO> docs = docDao.findByKbId(kbId);
        int docCount = (int) docs.stream().filter(d -> "ready".equals(d.getStatus())).count();
        List<KbChunkPO> chunks = chunkDao.findByKbId(kbId);
        int chunkCount = chunks.size();
        long totalTokens = docs.stream()
                .filter(d -> "ready".equals(d.getStatus()))
                .mapToLong(d -> d.getTotalTokens() != null ? d.getTotalTokens().longValue() : 0L)
                .sum();
        int conversationCount = kbDao.countConversations(kbId);

        String lastDocName = null;
        String lastDocAt = null;
        if (!docs.isEmpty()) {
            KbDocumentPO lastDoc = docs.get(0);
            lastDocName = lastDoc.getName();
            lastDocAt = lastDoc.getCreatedAt();
        }

        return KbStatsEntity.builder()
                .kbId(kbId)
                .docCount(docCount)
                .chunkCount(chunkCount)
                .totalTokens(totalTokens)
                .conversationCount(conversationCount)
                .indexStatus(kb.getIndexStatus())
                .lastDocName(lastDocName)
                .lastDocAt(lastDocAt)
                .build();
    }

    @Override
    public boolean clearConversations(String kbId) {
        return conversationDao.deleteByKbId(kbId) > 0;
    }

    @Override
    public boolean reindexDocument(String kbId, String docId) {
        // Delete existing chunks for this document
        chunkDao.deleteByDocId(docId);
        // Reset document status to pending
        docDao.updateStatus(docId, "pending", null);
        return true;
    }

    @Override
    public List<KbChunkEntity> fulltextSearch(String kbId, String query, int limit) {
        return chunkDao.fulltextSearch(kbId, query, limit).stream()
                .map(this::toChunkEntity)
                .collect(Collectors.toList());
    }

    @Override
    public List<String> sampleChunkContents(String kbId, int limit) {
        return chunkDao.sampleContents(kbId, limit);
    }

    // ==================== Conversion ====================

    private KbKnowledgeBasePO toKbPO(KbKnowledgeBaseEntity entity) {
        KbKnowledgeBasePO po = new KbKnowledgeBasePO();
        po.setId(entity.getId());
        po.setName(entity.getName());
        po.setDescription(entity.getDescription());
        po.setTags(entity.getTags());
        po.setChunkSize(entity.getChunkSize());
        po.setChunkOverlap(entity.getChunkOverlap());
        po.setStatus(entity.getStatus());
        po.setEmbeddingModel(entity.getEmbeddingModel());
        po.setEmbeddingChannelId(entity.getEmbeddingChannelId());
        po.setEmbeddingDim(entity.getEmbeddingDim());
        po.setDocCount(entity.getDocCount());
        po.setChunkCount(entity.getChunkCount());
        po.setTotalTokens(entity.getTotalTokens());
        po.setIndexStatus(entity.getIndexStatus());
        po.setCreatedAt(entity.getCreatedAt());
        po.setUpdatedAt(entity.getUpdatedAt());
        return po;
    }

    private KbKnowledgeBaseEntity toKbEntity(KbKnowledgeBasePO po) {
        return KbKnowledgeBaseEntity.builder()
                .id(po.getId())
                .name(po.getName())
                .description(po.getDescription())
                .tags(po.getTags())
                .chunkSize(po.getChunkSize())
                .chunkOverlap(po.getChunkOverlap())
                .status(po.getStatus())
                .embeddingModel(po.getEmbeddingModel())
                .embeddingChannelId(po.getEmbeddingChannelId())
                .embeddingDim(po.getEmbeddingDim())
                .docCount(po.getDocCount())
                .chunkCount(po.getChunkCount())
                .totalTokens(po.getTotalTokens())
                .indexStatus(po.getIndexStatus())
                .createdAt(po.getCreatedAt())
                .updatedAt(po.getUpdatedAt())
                .build();
    }

    private KbDocumentPO toDocPO(KbDocumentEntity entity) {
        KbDocumentPO po = new KbDocumentPO();
        po.setId(entity.getId());
        po.setKbId(entity.getKbId());
        po.setName(entity.getName());
        po.setSourceType(entity.getSourceType());
        po.setSourcePath(entity.getSourcePath());
        po.setStatus(entity.getStatus());
        po.setChunkCount(entity.getChunkCount());
        po.setTotalTokens(entity.getTotalTokens() != null ? entity.getTotalTokens().intValue() : 0);
        po.setErrorMessage(entity.getErrorMessage());
        po.setCreatedAt(entity.getCreatedAt());
        po.setUpdatedAt(entity.getUpdatedAt());
        return po;
    }

    private KbDocumentEntity toDocEntity(KbDocumentPO po) {
        return KbDocumentEntity.builder()
                .id(po.getId())
                .kbId(po.getKbId())
                .name(po.getName())
                .sourceType(po.getSourceType())
                .sourcePath(po.getSourcePath())
                .status(po.getStatus())
                .chunkCount(po.getChunkCount())
                .totalTokens(po.getTotalTokens() != null ? po.getTotalTokens().longValue() : 0L)
                .errorMessage(po.getErrorMessage())
                .createdAt(po.getCreatedAt())
                .updatedAt(po.getUpdatedAt())
                .build();
    }

    private KbChunkPO toChunkPO(KbChunkEntity entity) {
        KbChunkPO po = new KbChunkPO();
        po.setId(entity.getId());
        po.setDocId(entity.getDocId());
        po.setKbId(entity.getKbId());
        po.setContent(entity.getContent());
        po.setChunkIndex(entity.getChunkIndex());
        po.setTokenCount(entity.getTokenCount());
        po.setEmbedding(entity.getEmbedding());
        po.setChunkType(entity.getChunkType());
        po.setLanguage(entity.getLanguage());
        po.setMetadata(entity.getMetadata());
        po.setCreatedAt(entity.getCreatedAt());
        return po;
    }

    private KbChunkEntity toChunkEntity(KbChunkPO po) {
        return KbChunkEntity.builder()
                .id(po.getId())
                .docId(po.getDocId())
                .kbId(po.getKbId())
                .content(po.getContent())
                .chunkIndex(po.getChunkIndex())
                .tokenCount(po.getTokenCount())
                .embedding(po.getEmbedding())
                .chunkType(po.getChunkType())
                .language(po.getLanguage())
                .metadata(po.getMetadata())
                .createdAt(po.getCreatedAt())
                .build();
    }

    private KbTaskPO toTaskPO(KbTaskEntity entity) {
        KbTaskPO po = new KbTaskPO();
        po.setId(entity.getId());
        po.setKbId(entity.getKbId());
        po.setDocId(entity.getDocId());
        po.setTaskType(entity.getTaskType());
        po.setStatus(entity.getStatus());
        po.setProgress(entity.getProgress());
        po.setTotalItems(entity.getTotalItems());
        po.setDoneItems(entity.getDoneItems());
        po.setErrorMessage(entity.getErrorMessage());
        po.setCreatedAt(entity.getCreatedAt());
        po.setCompletedAt(entity.getCompletedAt());
        return po;
    }

    private KbTaskEntity toTaskEntity(KbTaskPO po) {
        return KbTaskEntity.builder()
                .id(po.getId())
                .kbId(po.getKbId())
                .docId(po.getDocId())
                .taskType(po.getTaskType())
                .status(po.getStatus())
                .progress(po.getProgress())
                .totalItems(po.getTotalItems())
                .doneItems(po.getDoneItems())
                .errorMessage(po.getErrorMessage())
                .createdAt(po.getCreatedAt())
                .completedAt(po.getCompletedAt())
                .build();
    }
}
