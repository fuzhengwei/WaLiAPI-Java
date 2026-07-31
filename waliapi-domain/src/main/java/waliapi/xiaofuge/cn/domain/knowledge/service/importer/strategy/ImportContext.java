package waliapi.xiaofuge.cn.domain.knowledge.service.importer.strategy;

import lombok.extern.slf4j.Slf4j;
import waliapi.xiaofuge.cn.domain.knowledge.adapter.port.IKbRepository;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.KbChunkEntity;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.KbDocumentEntity;
import waliapi.xiaofuge.cn.domain.knowledge.model.valobj.ChunkConfigVO;
import waliapi.xiaofuge.cn.domain.knowledge.model.valobj.ChunkMetadataVO;
import waliapi.xiaofuge.cn.domain.knowledge.service.IEmbedderService;
import waliapi.xiaofuge.cn.domain.knowledge.service.ITextSplitter;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * 导入上下文：封装各策略共享的辅助操作（分块、embedding、文档创建等）。
 * 策略实现通过此上下文访问底层服务，避免重复代码。
 */
@Slf4j
public class ImportContext {

    private final IKbRepository kbRepository;
    private final ITextSplitter textSplitter;
    private final IEmbedderService embedderService;

    public ImportContext(IKbRepository kbRepository, ITextSplitter textSplitter, IEmbedderService embedderService) {
        this.kbRepository = kbRepository;
        this.textSplitter = textSplitter;
        this.embedderService = embedderService;
    }

    /**
     * 导入单个文件内容：创建文档 → 分块 → embedding → 持久化
     *
     * @return 分块数量
     */
    public int importContent(String kbId, String filename, String sourceType, String sourcePath, String content) {
        // 创建文档记录
        KbDocumentEntity doc = createDocument(kbId, filename, sourceType, sourcePath);
        kbRepository.saveDoc(doc);

        // 分块
        ChunkConfigVO config = ChunkConfigVO.builder().build();
        ChunkMetadataVO metadata = ChunkMetadataVO.builder()
                .filePath(sourcePath)
                .build();

        List<KbChunkEntity> chunks = textSplitter.splitText(content, config, metadata);
        for (KbChunkEntity chunk : chunks) {
            chunk.setKbId(kbId);
            chunk.setDocId(doc.getId());
        }

        // embedding + 保存
        embedAndSave(kbId, chunks);
        kbRepository.saveChunkBatch(chunks);

        // 更新文档状态
        kbRepository.updateDocStatus(doc.getId(), "ready", null);

        return chunks.size();
    }

    /**
     * 保存来源记录
     */
    public void saveSource(String kbId, String docId, String sourceType) {
        kbRepository.saveSource(kbId, docId, null, sourceType);
    }

    /**
     * 对分块进行 embedding 并设置向量
     */
    private void embedAndSave(String kbId, List<KbChunkEntity> chunks) {
        if (chunks.isEmpty()) return;
        try {
            var kb = kbRepository.findKbById(kbId);
            String embeddingModel = kb != null && kb.getEmbeddingModel() != null
                    ? kb.getEmbeddingModel() : "text-embedding-3-small";
            for (KbChunkEntity chunk : chunks) {
                try {
                    float[] embedding = embedderService.embed(chunk.getContent(), embeddingModel);
                    chunk.setEmbedding(serializeEmbedding(embedding));
                } catch (Exception e) {
                    log.warn("分块 embedding 失败: {} -> {}", chunk.getId(), e.getMessage());
                }
            }
        } catch (Exception e) {
            log.warn("embedding 批处理失败: {}", e.getMessage());
        }
    }

    private byte[] serializeEmbedding(float[] embedding) {
        ByteBuffer buffer = ByteBuffer.allocate(embedding.length * 4);
        buffer.order(ByteOrder.LITTLE_ENDIAN);
        for (float f : embedding) {
            buffer.putFloat(f);
        }
        return buffer.array();
    }

    private KbDocumentEntity createDocument(String kbId, String name, String sourceType, String sourcePath) {
        String now = OffsetDateTime.now().toString();
        return KbDocumentEntity.builder()
                .kbId(kbId)
                .name(name)
                .sourceType(sourceType)
                .sourcePath(sourcePath)
                .status("processing")
                .chunkCount(0)
                .totalTokens(0L)
                .createdAt(now)
                .updatedAt(now)
                .build();
    }
}
