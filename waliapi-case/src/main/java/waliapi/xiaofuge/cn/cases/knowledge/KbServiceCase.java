package waliapi.xiaofuge.cn.cases.knowledge;

import lombok.extern.slf4j.Slf4j;
import com.alibaba.fastjson.JSON;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import waliapi.xiaofuge.cn.api.dto.*;
import waliapi.xiaofuge.cn.domain.knowledge.adapter.port.IKbRepository;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.KbChunkEntity;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.KbDocumentEntity;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.KbKnowledgeBaseEntity;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.KbStatsEntity;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.KbTaskEntity;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.RagAnswerEntity;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.SearchResultEntity;
import waliapi.xiaofuge.cn.domain.knowledge.model.valobj.ChunkConfigVO;
import waliapi.xiaofuge.cn.domain.knowledge.model.valobj.ChunkMetadataVO;
import waliapi.xiaofuge.cn.domain.knowledge.service.EmbedderService;
import waliapi.xiaofuge.cn.domain.knowledge.service.ImporterService;
import waliapi.xiaofuge.cn.domain.knowledge.service.IndexService;
import waliapi.xiaofuge.cn.domain.knowledge.service.RagService;
import waliapi.xiaofuge.cn.domain.knowledge.service.TextSplitter;
import waliapi.xiaofuge.cn.types.exception.AppException;

import java.nio.ByteBuffer;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 知识库用例服务实现
 * 实现 IKbService 接口，调用 domain 层服务完成业务逻辑
 */
@Slf4j
@Service
public class KbServiceCase implements IKbServiceCase {

    private final IKbRepository kbRepository;
    private final RagService ragService;
    private final TextSplitter textSplitter;
    private final EmbedderService embedderService;
    private final IndexService indexService;
    private final ImporterService importerService;

    public KbServiceCase(IKbRepository kbRepository, RagService ragService,
                         TextSplitter textSplitter, EmbedderService embedderService,
                         IndexService indexService, ImporterService importerService) {
        this.kbRepository = kbRepository;
        this.ragService = ragService;
        this.textSplitter = textSplitter;
        this.embedderService = embedderService;
        this.indexService = indexService;
        this.importerService = importerService;
    }

    // ==================== 知识库CRUD ====================

    @Override
    public KbKnowledgeBaseDTO createKb(CreateKbDTO dto) {
        String now = OffsetDateTime.now().toString();
        KbKnowledgeBaseEntity entity = KbKnowledgeBaseEntity.builder()
                .id(UUID.randomUUID().toString())
                .name(dto.getName())
                .description(dto.getDescription())
                .tags(dto.getTags())
                .chunkSize(dto.getChunkSize() != null ? dto.getChunkSize() : 512)
                .chunkOverlap(dto.getChunkOverlap() != null ? dto.getChunkOverlap() : 50)
                .status(1)
                .embeddingModel(dto.getEmbeddingModel())
                .embeddingChannelId(dto.getEmbeddingChannelId())
                .embeddingDim(0)
                .indexStatus("none")
                .createdAt(now)
                .updatedAt(now)
                .build();
        kbRepository.saveKb(entity);
        return toKbDTO(entity);
    }

    @Override
    public KbKnowledgeBaseDTO getKb(String id) {
        KbKnowledgeBaseEntity entity = kbRepository.findKbById(id);
        return entity != null ? toKbDTO(entity) : null;
    }

    @Override
    public List<KbKnowledgeBaseDTO> listKbs() {
        return kbRepository.findAllKb().stream()
                .map(this::toKbDTO)
                .collect(Collectors.toList());
    }

    @Override
    public boolean updateKb(String id, KbKnowledgeBaseDTO dto) {
        KbKnowledgeBaseEntity entity = kbRepository.findKbById(id);
        if (entity == null) return false;

        if (dto.getName() != null) entity.setName(dto.getName());
        if (dto.getDescription() != null) entity.setDescription(dto.getDescription());
        if (dto.getTags() != null) entity.setTags(dto.getTags());
        if (dto.getChunkSize() != null) entity.setChunkSize(dto.getChunkSize());
        if (dto.getChunkOverlap() != null) entity.setChunkOverlap(dto.getChunkOverlap());
        if (dto.getStatus() != null) entity.setStatus(dto.getStatus());
        if (dto.getEmbeddingModel() != null) entity.setEmbeddingModel(dto.getEmbeddingModel());
        if (dto.getEmbeddingChannelId() != null) entity.setEmbeddingChannelId(dto.getEmbeddingChannelId());

        kbRepository.updateKb(entity);
        return true;
    }

    @Override
    public boolean deleteKb(String id) {
        kbRepository.deleteKbById(id);
        return true;
    }

    // ==================== 文档管理 ====================

    @Override
    public KbDocumentDTO uploadDoc(String kbId, UploadDocDTO dto) {
        String now = OffsetDateTime.now().toString();
        KbDocumentEntity entity = KbDocumentEntity.builder()
                .id(UUID.randomUUID().toString())
                .kbId(kbId)
                .name(dto.getFilename())
                .sourceType(dto.getSourceType() != null ? dto.getSourceType() : "file")
                .sourcePath(dto.getFilename())
                .status("pending")
                .chunkCount(0)
                .totalTokens(0L)
                .createdAt(now)
                .updatedAt(now)
                .build();
        kbRepository.saveDoc(entity);

        // 创建导入任务
        KbTaskEntity task = KbTaskEntity.builder()
                .id(UUID.randomUUID().toString())
                .kbId(kbId)
                .docId(entity.getId())
                .taskType("import")
                .status("pending")
                .progress(0)
                .totalItems(0)
                .doneItems(0)
                .createdAt(now)
                .build();
        kbRepository.saveTask(task);

        // 异步执行文档导入流水线
        runDocImportPipeline(kbId, entity.getId(), task.getId(), dto);

        return toDocDTO(entity);
    }

    /**
     * 异步执行文档导入流水线：分块 → 向量化 → 入库
     *
     * @param kbId    知识库ID
     * @param docId   文档ID
     * @param taskId  任务ID
     * @param dto     上传文档DTO（含内容、文件类型等）
     */
    @Async
    public void runDocImportPipeline(String kbId, String docId, String taskId, UploadDocDTO dto) {
        try {
            // 1. 更新 task 状态为 processing
            kbRepository.updateTaskStatus(taskId, "processing", null);

            // 获取知识库配置
            KbKnowledgeBaseEntity kb = kbRepository.findKbById(kbId);
            if (kb == null) {
                throw new RuntimeException("知识库不存在: " + kbId);
            }

            // 2. 解码内容（UploadDocDTO.content 是 Base64 编码）
            String rawContent = dto.getContent();
            String content;
            try {
                byte[] decoded = java.util.Base64.getDecoder().decode(rawContent);
                content = new String(decoded, java.nio.charset.StandardCharsets.UTF_8);
            } catch (Exception e) {
                // 如果不是 Base64，直接使用原始内容
                content = rawContent;
            }
            String fileType = dto.getFileType() != null ? dto.getFileType() : "txt";
            ChunkConfigVO chunkConfig = ChunkConfigVO.builder()
                    .chunkSize(kb.getChunkSize())
                    .chunkOverlap(kb.getChunkOverlap())
                    .build();
            ChunkMetadataVO chunkMetadata = ChunkMetadataVO.builder()
                    .filePath(dto.getFilename())
                    .build();

            List<KbChunkEntity> chunks = textSplitter.split(content, fileType, chunkConfig, chunkMetadata);

            if (chunks.isEmpty()) {
                throw new RuntimeException("文档内容为空或分块结果为空");
            }

            // 3. 更新 document 状态为 processing
            String now = OffsetDateTime.now().toString();
            kbRepository.updateDocStatus(docId, "processing", null);

            // 4. 批量向量化
            String embeddingModel = kb.getEmbeddingModel() != null ? kb.getEmbeddingModel() : "text-embedding-3-small";
            List<String> chunkContents = chunks.stream()
                    .map(KbChunkEntity::getContent)
                    .collect(Collectors.toList());
            List<float[]> embeddings = embedderService.embed(chunkContents, embeddingModel);

            // 5. 将分块和向量保存到数据库
            int totalTokens = 0;
            for (int i = 0; i < chunks.size(); i++) {
                KbChunkEntity chunk = chunks.get(i);
                chunk.setKbId(kbId);
                chunk.setDocId(docId);
                chunk.setCreatedAt(now);

                if (i < embeddings.size() && embeddings.get(i).length > 0) {
                    chunk.setEmbedding(serializeEmbedding(embeddings.get(i)));
                }

                totalTokens += chunk.getTokenCount() != null ? chunk.getTokenCount() : 0;

                // 更新任务进度
                kbRepository.updateTaskProgress(taskId, i + 1, (int) ((i + 1) * 100.0 / chunks.size()));
            }

            // 批量保存分块
            kbRepository.saveChunkBatch(chunks);

            // 6. 更新 document 的 chunkCount、totalTokens、status=ready
            KbDocumentEntity docUpdate = kbRepository.findDocById(docId);
            if (docUpdate != null) {
                docUpdate.setChunkCount(chunks.size());
                docUpdate.setTotalTokens((long) totalTokens);
                docUpdate.setStatus("ready");
                docUpdate.setUpdatedAt(OffsetDateTime.now().toString());
                kbRepository.updateDoc(docUpdate);
            }

            // 7. 更新 task 状态为 completed，progress=100
            String completedAt = OffsetDateTime.now().toString();
            KbTaskEntity taskUpdate = kbRepository.findTaskById(taskId);
            if (taskUpdate != null) {
                taskUpdate.setStatus("completed");
                taskUpdate.setProgress(100);
                taskUpdate.setTotalItems(chunks.size());
                taskUpdate.setDoneItems(chunks.size());
                taskUpdate.setCompletedAt(completedAt);
                kbRepository.updateTask(taskUpdate);
            }

            // 8. 更新知识库的 docCount、chunkCount、totalTokens、indexStatus、embeddingDim
            if (kb != null) {
                List<KbDocumentEntity> docs = kbRepository.findDocByKbId(kbId);
                int docCount = (int) docs.stream().filter(d -> "ready".equals(d.getStatus())).count();
                List<KbChunkEntity> allChunks = kbRepository.findChunkByKbId(kbId);
                int chunkCount = allChunks.size();
                long allTokens = docs.stream()
                        .filter(d -> "ready".equals(d.getStatus()))
                        .mapToLong(d -> d.getTotalTokens() != null ? d.getTotalTokens() : 0L)
                        .sum();

                kb.setDocCount(docCount);
                kb.setChunkCount(chunkCount);
                kb.setTotalTokens(allTokens);
                kb.setIndexStatus("ready");
                // 更新 embeddingDim：从实际向量维度获取
                if (!embeddings.isEmpty() && embeddings.get(0).length > 0) {
                    kb.setEmbeddingDim(embeddings.get(0).length);
                }
                kb.setUpdatedAt(OffsetDateTime.now().toString());
                kbRepository.updateKb(kb);

                // 自动提取标签并写入知识库 tags 字段
                try {
                    List<KbTagDTO> autoTags = getTags(kbId, 10);
                    if (!autoTags.isEmpty()) {
                        List<String> tagWords = autoTags.stream()
                                .map(KbTagDTO::getWord)
                                .collect(Collectors.toList());
                        kb.setTags(JSON.toJSONString(tagWords));
                        kb.setUpdatedAt(OffsetDateTime.now().toString());
                        kbRepository.updateKb(kb);
                        log.info("知识库标签自动提取完成: kbId={}, tags={}", kbId, tagWords);
                    }
                } catch (Exception tagEx) {
                    log.warn("标签自动提取失败（不影响导入）: kbId={}, err={}", kbId, tagEx.getMessage());
                }
            }

            log.info("文档导入流水线完成: kbId={}, docId={}, chunks={}", kbId, docId, chunks.size());

        } catch (Exception e) {
            log.error("文档导入流水线失败: kbId={}, docId={}, taskId={}", kbId, docId, taskId, e);
            // 错误处理：更新 task 和 document 状态
            String errorMsg;
            if (e instanceof AppException appEx && appEx.getInfo() != null) {
                errorMsg = appEx.getInfo();
            } else if (e.getMessage() != null) {
                errorMsg = e.getMessage();
            } else {
                errorMsg = e.getClass().getSimpleName();
            }
            kbRepository.updateTaskStatus(taskId, "failed", errorMsg);
            kbRepository.updateDocStatus(docId, "error", errorMsg);
        }
    }

    /**
     * 将 float[] 序列化为 byte[]（小端序，4字节/float）
     * 与 RetrieverService.deserializeEmbedding 互逆
     *
     * @param vector float 向量
     * @return 二进制数据
     */
    private byte[] serializeEmbedding(float[] vector) {
        if (vector == null || vector.length == 0) {
            return new byte[0];
        }
        ByteBuffer buffer = ByteBuffer.allocate(vector.length * 4);
        buffer.order(java.nio.ByteOrder.LITTLE_ENDIAN);
        for (float v : vector) {
            buffer.putFloat(v);
        }
        return buffer.array();
    }

    @Override
    public KbDocumentDTO getDoc(String kbId, String docId) {
        KbDocumentEntity entity = kbRepository.findDocById(docId);
        if (entity == null || !kbId.equals(entity.getKbId())) return null;
        return toDocDTO(entity);
    }

    @Override
    public List<KbDocumentDTO> listDocs(String kbId) {
        return kbRepository.findDocByKbId(kbId).stream()
                .map(this::toDocDTO)
                .collect(Collectors.toList());
    }

    @Override
    public boolean deleteDoc(String kbId, String docId) {
        kbRepository.deleteDocById(docId);
        return true;
    }

    // ==================== RAG问答 ====================

    @Override
    public KbAskResponseDTO ask(String kbId, KbAskRequestDTO request) {
        KbKnowledgeBaseEntity kb = kbRepository.findKbById(kbId);
        if (kb == null) {
            return KbAskResponseDTO.builder()
                    .answer("知识库不存在")
                    .build();
        }

        String embeddingModel = kb.getEmbeddingModel() != null ? kb.getEmbeddingModel() : "text-embedding-3-small";
        String chatModel = request.getModel() != null ? request.getModel() : "gpt-4.1";
        int topK = request.getTopK() != null ? request.getTopK() : 5;

        List<RagService.ConversationMessage> history = convertHistory(request.getHistory());

        RagAnswerEntity answer;
        if (request.getSearchMode() != null && !"hybrid".equals(request.getSearchMode())) {
            answer = ragService.askWithConfig(
                    kbId, request.getQuestion(), embeddingModel, chatModel,
                    topK, request.getSearchMode(),
                    request.getVectorWeight() != null ? request.getVectorWeight() : 0.7f,
                    request.getKeywordWeight() != null ? request.getKeywordWeight() : 0.3f,
                    history);
        } else {
            answer = ragService.ask(kbId, request.getQuestion(), embeddingModel, chatModel, topK, history);
        }

        // 保存对话记录
        kbRepository.saveConversation(kbId, "user", request.getQuestion());
        kbRepository.saveConversation(kbId, "assistant", answer.getAnswer());

        return toAskResponseDTO(answer);
    }

    @Override
    public KbAskResponseDTO deepResearch(String kbId, KbAskRequestDTO request) {
        KbKnowledgeBaseEntity kb = kbRepository.findKbById(kbId);
        if (kb == null) {
            return KbAskResponseDTO.builder()
                    .answer("知识库不存在")
                    .build();
        }

        String embeddingModel = kb.getEmbeddingModel() != null ? kb.getEmbeddingModel() : "text-embedding-3-small";
        String chatModel = request.getModel() != null ? request.getModel() : "gpt-4.1";
        int topK = request.getTopK() != null ? request.getTopK() : 5;
        int maxRounds = request.getMaxRounds() != null ? request.getMaxRounds() : 3;

        RagAnswerEntity answer = ragService.deepResearch(
                kbId, request.getQuestion(), embeddingModel, chatModel, topK, maxRounds);

        // 保存对话记录
        kbRepository.saveConversation(kbId, "user", request.getQuestion());
        kbRepository.saveConversation(kbId, "assistant", answer.getAnswer());

        return toAskResponseDTO(answer);
    }

    // ==================== 任务 ====================

    @Override
    public Map<String, Object> getTask(String kbId, String taskId) {
        KbTaskEntity entity = kbRepository.findTaskById(taskId);
        if (entity == null || !kbId.equals(entity.getKbId())) {
            return Collections.emptyMap();
        }
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", entity.getId());
        map.put("kbId", entity.getKbId());
        map.put("docId", entity.getDocId());
        map.put("taskType", entity.getTaskType());
        map.put("status", entity.getStatus());
        map.put("progress", entity.getProgress());
        map.put("totalItems", entity.getTotalItems());
        map.put("doneItems", entity.getDoneItems());
        map.put("errorMessage", entity.getErrorMessage());
        map.put("createdAt", entity.getCreatedAt());
        map.put("completedAt", entity.getCompletedAt());
        return map;
    }

    // ==================== 对话历史 ====================

    @Override
    public List<Map<String, String>> getConversations(String kbId) {
        return kbRepository.findByKbIdConversation(kbId);
    }

    // ==================== 扩展操作 ====================

    @Override
    public List<KbSearchResultDTO> searchKb(String kbId, KbSearchRequestDTO request) {
        int topK = request.getTopK() != null ? request.getTopK() : 5;
        String searchMode = request.getSearchMode() != null ? request.getSearchMode() : "keyword";

        List<KbChunkEntity> chunks = kbRepository.findChunkByKbId(kbId);
        if (chunks.isEmpty()) {
            return List.of();
        }

        // 获取知识库的 embeddingModel
        KbKnowledgeBaseEntity kb = kbRepository.findKbById(kbId);
        String embeddingModel = kb != null && kb.getEmbeddingModel() != null ? kb.getEmbeddingModel() : "text-embedding-3-small";

        // Use ragService for search (keyword mode doesn't need embedding)
        List<SearchResultEntity> results = ragService.searchByMode(kbId, request.getQuery(), topK, searchMode, embeddingModel);

        return results.stream().map(r -> KbSearchResultDTO.builder()
                .chunkId(r.getChunkId())
                .docId(r.getDocId())
                .filename(r.getFilename())
                .content(r.getContent())
                .score(r.getScore())
                .metadata(r.getMetadata())
                .build()
        ).collect(Collectors.toList());
    }

    @Override
    public KbStatsDTO getKbStats(String kbId) {
        KbStatsEntity entity = kbRepository.getKbStats(kbId);
        if (entity == null) return null;
        return KbStatsDTO.builder()
                .kbId(entity.getKbId())
                .docCount(entity.getDocCount())
                .chunkCount(entity.getChunkCount())
                .totalTokens(entity.getTotalTokens())
                .conversationCount(entity.getConversationCount())
                .indexStatus(entity.getIndexStatus())
                .lastDocName(entity.getLastDocName())
                .lastDocAt(entity.getLastDocAt())
                .build();
    }

    @Override
    public boolean clearConversations(String kbId) {
        return kbRepository.clearConversations(kbId);
    }

    @Override
    public boolean reindexDocument(String kbId, String docId) {
        // 查找文档
        KbDocumentEntity doc = kbRepository.findDocById(docId);
        if (doc == null) {
            throw new AppException("文档不存在");
        }

        // 重置状态
        kbRepository.updateDocStatus(docId, "processing", null);

        // 异步重新导入
        new Thread(() -> {
            try {
                // 获取已有 chunks
                List<KbChunkEntity> chunks = kbRepository.findChunkByDocId(docId);
                if (chunks.isEmpty()) {
                    kbRepository.updateDocStatus(docId, "error", "无分块数据，请重新上传文档");
                    return;
                }

                // 获取知识库配置
                KbKnowledgeBaseEntity kb = kbRepository.findKbById(kbId);
                String embeddingModel = kb != null && kb.getEmbeddingModel() != null
                        ? kb.getEmbeddingModel() : "text-embedding-3-small";

                // 重新向量化所有 chunks
                int totalTokens = 0;
                for (KbChunkEntity chunk : chunks) {
                    if (chunk.getTokenCount() != null) {
                        totalTokens += chunk.getTokenCount();
                    }
                    // 重新生成 embedding
                    float[] embedding = embedderService.embed(chunk.getContent(), embeddingModel);
                    chunk.setEmbedding(IndexService.serializeVector(embedding));
                    kbRepository.updateChunkEmbedding(chunk.getId(), chunk.getEmbedding());
                }

                // 更新文档状态
                doc.setChunkCount(chunks.size());
                doc.setTotalTokens((long) totalTokens);
                doc.setStatus("ready");
                doc.setUpdatedAt(OffsetDateTime.now().toString());
                kbRepository.updateDoc(doc);

                // 更新知识库统计
                List<KbDocumentEntity> docs2 = kbRepository.findDocByKbId(kbId);
                int docCount = (int) docs2.stream().filter(d -> "ready".equals(d.getStatus())).count();
                List<KbChunkEntity> allChunks = kbRepository.findChunkByKbId(kbId);
                int chunkCount = allChunks.size();
                long allTokens = docs2.stream()
                        .filter(d -> "ready".equals(d.getStatus()))
                        .mapToLong(d -> d.getTotalTokens() != null ? d.getTotalTokens() : 0L)
                        .sum();
                kb.setDocCount(docCount);
                kb.setChunkCount(chunkCount);
                kb.setTotalTokens(allTokens);
                kb.setIndexStatus("ready");
                kb.setUpdatedAt(OffsetDateTime.now().toString());
                kbRepository.updateKb(kb);

                // 自动提取标签
                try {
                    List<KbTagDTO> autoTags = getTags(kbId, 10);
                    if (!autoTags.isEmpty() && kb != null) {
                        List<String> tagWords = autoTags.stream()
                                .map(KbTagDTO::getWord)
                                .collect(Collectors.toList());
                        kb.setTags(JSON.toJSONString(tagWords));
                        kb.setUpdatedAt(OffsetDateTime.now().toString());
                        kbRepository.updateKb(kb);
                    }
                } catch (Exception tagEx) {
                    log.warn("标签提取失败: {}", tagEx.getMessage());
                }

                log.info("文档重新索引完成: kbId={}, docId={}, chunks={}", kbId, docId, chunks.size());
            } catch (Exception e) {
                log.error("文档重新索引失败: kbId={}, docId={}", kbId, docId, e);
                kbRepository.updateDocStatus(docId, "error", e.getMessage());
            }
        });

        return true;
    }

    // ==================== 索引管理 ====================

    @Override
    public Map<String, Object> buildIndex(String kbId) {
        return indexService.buildIndex(kbId);
    }

    @Override
    public Map<String, String> getIndexStatus(String kbId) {
        return indexService.getIndexStatus(kbId);
    }

    @Override
    public Map<String, Object> dropIndex(String kbId) {
        return indexService.dropIndex(kbId);
    }

    // ==================== 来源管理 ====================

    @Override
    public List<Map<String, String>> listSources(String kbId) {
        return kbRepository.findByKbIdSource(kbId);
    }

    @Override
    public Map<String, Object> importSource(String kbId, ImportSourceDTO dto) {
        String sourceType = dto.getSourceType();
        int chunkCount = 0;
        String sourceId = UUID.randomUUID().toString();

        if ("git".equals(sourceType)) {
            chunkCount = importerService.importGitRepo(kbId, sourceId, dto.getRepoUrl(),
                    dto.getBranch(), dto.getToken(), dto.getExcludedDirs(),
                    dto.getIncludedFiles(), dto.getMaxFileSize() != null ? dto.getMaxFileSize() : 0);
        } else if ("url".equals(sourceType)) {
            chunkCount = importerService.importUrl(kbId, sourceId, dto.getUrl());
        } else if ("local_dir".equals(sourceType)) {
            chunkCount = importerService.importLocalDir(kbId, sourceId, dto.getDirPath(),
                    dto.getExcludedDirs(), dto.getIncludedFiles(),
                    dto.getMaxFileSize() != null ? dto.getMaxFileSize() : 0);
        } else {
            return Map.of("success", false, "message", "不支持的来源类型: " + sourceType);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", chunkCount > 0);
        result.put("sourceType", sourceType);
        result.put("chunkCount", chunkCount);
        return result;
    }

    @Override
    public boolean deleteSource(String kbId, String sourceId) {
        // 目前 source 没有独立删除接口，返回 true
        return true;
    }

    // ==================== 标签管理 ====================

    @Override
    public List<KbTagDTO> getTags(String kbId, Integer limit) {
        int topN = limit != null ? limit : 15;

        // 1. 随机采样 200 条 chunk 内容
        List<String> contents = kbRepository.sampleChunkContents(kbId, 200);
        if (contents == null || contents.isEmpty()) {
            return List.of();
        }

        // 2. 中英文词频分析
        Map<String, Integer> wordFreq = new HashMap<>();
        Set<String> stopwordSet = buildStopwordSet();

        for (String content : contents) {
            extractWords(content, wordFreq, stopwordSet);
        }

        // 3. 按频次排序取 Top N
        return wordFreq.entrySet().stream()
                .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .limit(topN)
                .map(e -> KbTagDTO.builder()
                        .word(e.getKey())
                        .count(e.getValue())
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    public List<KbTagDTO> refreshTags(String kbId, Integer limit) {
        List<KbTagDTO> tags = getTags(kbId, limit != null ? limit : 10);
        if (!tags.isEmpty()) {
            KbKnowledgeBaseEntity kb = kbRepository.findKbById(kbId);
            if (kb != null) {
                List<String> tagWords = tags.stream()
                        .map(KbTagDTO::getWord)
                        .collect(Collectors.toList());
                kb.setTags(JSON.toJSONString(tagWords));
                kb.setUpdatedAt(OffsetDateTime.now().toString());
                kbRepository.updateKb(kb);
                log.info("知识库标签刷新完成: kbId={}, tags={}", kbId, tagWords);
            }
        }
        return tags;
    }

    /**
     * 构建停用词集合（中英文 + 代码常见词）
     * 对应 Rust 版 STOPWORDS 常量
     */
    private Set<String> buildStopwordSet() {
        Set<String> set = new HashSet<>();
        Collections.addAll(set,
                // English
                "the", "a", "an", "is", "are", "was", "were", "be", "been", "being",
                "have", "has", "had", "do", "does", "did", "will", "would", "could",
                "should", "may", "might", "must", "shall", "can", "need",
                "of", "to", "in", "for", "on", "at", "by", "with", "from",
                "as", "into", "through", "during", "before", "after", "above", "below",
                "up", "down", "out", "off", "over", "under", "again", "further",
                "then", "once", "here", "there", "when", "where", "why", "how",
                "all", "each", "every", "both", "few", "more", "most", "other",
                "some", "such", "no", "nor", "not", "only", "own", "same", "so",
                "than", "too", "very", "just", "also", "if", "or", "and", "but",
                // Code / tech common
                "function", "return", "const", "let", "var", "class", "import",
                "export", "default", "pub", "fn", "use", "mod", "struct",
                "impl", "self", "crate", "async", "await", "type", "enum",
                "true", "false", "null", "none", "some", "ok", "err",
                "string", "vec", "option", "result",
                // Chinese
                "的", "了", "在", "是", "我", "有", "和", "就", "不", "人",
                "都", "一", "一个", "上", "也", "很", "到", "说", "要", "去",
                "你", "会", "着", "没有", "看", "好", "自己", "这", "那",
                "与", "或", "但", "而", "且", "则", "于", "以", "及", "为",
                "可", "能", "对", "中", "等", "使", "其", "之", "所"
        );
        return set;
    }

    /**
     * 从文本中提取词条：英文单词（4+ 字符）+ 中文 bigram
     * 对应 Rust 版的词频分析逻辑
     */
    private void extractWords(String content, Map<String, Integer> wordFreq, Set<String> stopwordSet) {
        if (content == null || content.isEmpty()) return;

        char[] chars = content.toCharArray();

        // 英文单词提取
        StringBuilder currentWord = new StringBuilder();
        for (char ch : chars) {
            if (Character.isLetterOrDigit(ch) && ch < 128 || ch == '_' || ch == '-') {
                currentWord.append(ch);
            } else {
                flushWord(currentWord, wordFreq, stopwordSet);
                currentWord.setLength(0);
            }
        }
        flushWord(currentWord, wordFreq, stopwordSet);

        // 中文 bigram 提取
        Character prevCjk = null;
        for (char ch : chars) {
            boolean isCjk = (ch >= '\u4e00' && ch <= '\u9fff') || (ch >= '\u3400' && ch <= '\u4dbf');
            if (isCjk) {
                if (prevCjk != null) {
                    String prevStr = String.valueOf(prevCjk);
                    String chStr = String.valueOf(ch);
                    if (!stopwordSet.contains(prevStr) && !stopwordSet.contains(chStr)) {
                        String bigram = "" + prevCjk + ch;
                        wordFreq.merge(bigram, 1, Integer::sum);
                    }
                }
                prevCjk = ch;
            } else {
                prevCjk = null;
            }
        }
    }

    /**
     * 提交一个英文单词到词频表（长度 >= 4 且非停用词）
     */
    private void flushWord(StringBuilder word, Map<String, Integer> wordFreq, Set<String> stopwordSet) {
        if (word.length() >= 4) {
            String lower = word.toString().toLowerCase();
            if (!stopwordSet.contains(lower)) {
                wordFreq.merge(lower, 1, Integer::sum);
            }
        }
    }

    // ==================== 转换方法 ====================

    private KbKnowledgeBaseDTO toKbDTO(KbKnowledgeBaseEntity entity) {
        return KbKnowledgeBaseDTO.builder()
                .id(entity.getId())
                .name(entity.getName())
                .description(entity.getDescription())
                .tags(entity.getTags())
                .chunkSize(entity.getChunkSize())
                .chunkOverlap(entity.getChunkOverlap())
                .docCount(entity.getDocCount())
                .chunkCount(entity.getChunkCount())
                .totalTokens(entity.getTotalTokens())
                .status(entity.getStatus())
                .indexStatus(entity.getIndexStatus())
                .embeddingModel(entity.getEmbeddingModel())
                .embeddingChannelId(entity.getEmbeddingChannelId())
                .embeddingDim(entity.getEmbeddingDim())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    private KbDocumentDTO toDocDTO(KbDocumentEntity entity) {
        return KbDocumentDTO.builder()
                .id(entity.getId())
                .kbId(entity.getKbId())
                .name(entity.getName())
                .sourceType(entity.getSourceType())
                .sourcePath(entity.getSourcePath())
                .status(entity.getStatus())
                .chunkCount(entity.getChunkCount())
                .totalTokens(entity.getTotalTokens())
                .errorMessage(entity.getErrorMessage())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    private KbAskResponseDTO toAskResponseDTO(RagAnswerEntity entity) {
        List<Map<String, Object>> sourcesList = new ArrayList<>();
        if (entity.getSources() != null) {
            for (var s : entity.getSources()) {
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("filename", s.getFilename());
                map.put("score", s.getScore());
                map.put("snippet", s.getSnippet());
                sourcesList.add(map);
            }
        }

        Map<String, Object> usageMap = new LinkedHashMap<>();
        if (entity.getUsage() != null) {
            usageMap.put("promptTokens", entity.getUsage().getPromptTokens());
            usageMap.put("completionTokens", entity.getUsage().getCompletionTokens());
            usageMap.put("totalTokens", entity.getUsage().getTotalTokens());
        }

        List<Map<String, Object>> detailsList = new ArrayList<>();
        if (entity.getRetrievalDetails() != null) {
            for (var d : entity.getRetrievalDetails()) {
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("chunkId", d.getChunkId());
                map.put("filename", d.getFilename());
                map.put("score", d.getScore());
                map.put("vectorScore", d.getVectorScore());
                map.put("keywordScore", d.getKeywordScore());
                map.put("snippet", d.getSnippet());
                map.put("symbolName", d.getSymbolName());
                map.put("symbolKind", d.getSymbolKind());
                detailsList.add(map);
            }
        }

        return KbAskResponseDTO.builder()
                .answer(entity.getAnswer())
                .sources(sourcesList)
                .usage(usageMap)
                .retrievalDetails(detailsList)
                .build();
    }

    private List<RagService.ConversationMessage> convertHistory(List<Map<String, String>> history) {
        if (history == null || history.isEmpty()) return null;
        return history.stream()
                .map(m -> RagService.ConversationMessage.builder()
                        .role(m.get("role"))
                        .content(m.get("content"))
                        .build())
                .collect(Collectors.toList());
    }
}
