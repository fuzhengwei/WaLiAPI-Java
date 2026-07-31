package waliapi.xiaofuge.cn.domain.knowledge.service.index;

import com.alibaba.fastjson.JSON;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import waliapi.xiaofuge.cn.domain.knowledge.adapter.port.IKbRepository;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.KbChunkEntity;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.SearchResultEntity;
import waliapi.xiaofuge.cn.domain.knowledge.service.IIndexService;
import waliapi.xiaofuge.cn.domain.knowledge.model.index.HnswIndex;

import java.io.File;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
@Component
public class IndexService implements IIndexService {

    private final IKbRepository kbRepository;

    private static final String INDEX_DIR = System.getProperty("user.dir") + "/data/index";
    private static final int DEFAULT_MAX_M = 16;
    private static final int DEFAULT_EF_CONSTRUCTION = 200;
    private static final int DEFAULT_EF_SEARCH = 50;

    public IndexService(IKbRepository kbRepository) {
        this.kbRepository = kbRepository;
        // 确保索引目录存在
        java.io.File indexDir = new java.io.File(INDEX_DIR);
        if (!indexDir.exists()) {
            indexDir.mkdirs();
        }
        log.info("HNSW 索引目录: {}", INDEX_DIR);
    }

    /**
     * 构建索引
     */
    public Map<String, Object> buildIndex(String kbId) {
        log.info("开始构建索引: kbId={}", kbId);

        List<KbChunkEntity> chunks = kbRepository.findChunkByKbId(kbId);
        if (chunks.isEmpty()) {
            return Map.of("success", false, "message", "没有可索引的分块");
        }

        // 解析向量
        List<Integer> ids = new ArrayList<>();
        List<float[]> vectors = new ArrayList<>();
        int skipped = 0;

        for (int i = 0; i < chunks.size(); i++) {
            KbChunkEntity chunk = chunks.get(i);
            float[] vector = deserializeVector(chunk.getEmbedding());
            if (vector != null && vector.length > 0) {
                ids.add(i);
                vectors.add(vector);
            } else {
                skipped++;
            }
        }

        if (ids.isEmpty()) {
            return Map.of("success", false, "message", "没有有效的嵌入向量（需要先调用 Embedder 生成向量）");
        }

        // 构建索引
        int dim = vectors.get(0).length;
        HnswIndex index = new HnswIndex(dim, DEFAULT_MAX_M, DEFAULT_EF_CONSTRUCTION, DEFAULT_EF_SEARCH);
        index.build(ids, vectors);

        // 保存到文件
        String indexPath = INDEX_DIR + "/" + kbId + ".index";
        index.save(indexPath);

        // 更新索引元数据
        kbRepository.upsertIndexMeta(kbId, "index_type", "hnsw");
        kbRepository.upsertIndexMeta(kbId, "embedding_dim", String.valueOf(dim));
        kbRepository.upsertIndexMeta(kbId, "chunk_count", String.valueOf(ids.size()));
        kbRepository.upsertIndexMeta(kbId, "index_path", indexPath);
        kbRepository.upsertIndexMeta(kbId, "built_at", java.time.OffsetDateTime.now().toString());
        kbRepository.upsertIndexMeta(kbId, "status", "ready");

        log.info("索引构建完成: kbId={}, 总分块={}, 已索引={}, 跳过={}", kbId, chunks.size(), ids.size(), skipped);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("totalChunks", chunks.size());
        result.put("indexedChunks", ids.size());
        result.put("skipped", skipped);
        result.put("indexPath", indexPath);
        return result;
    }

    /**
     * 查询索引状态
     */
    public Map<String, String> getIndexStatus(String kbId) {
        return kbRepository.findIndexMetaByKbId(kbId);
    }

    /**
     * 删除索引
     */
    public Map<String, Object> dropIndex(String kbId) {
        String indexPath = INDEX_DIR + "/" + kbId + ".index";
        File file = new File(indexPath);
        boolean deleted = file.delete();

        kbRepository.upsertIndexMeta(kbId, "status", "none");
        kbRepository.upsertIndexMeta(kbId, "chunk_count", "0");
        kbRepository.upsertIndexMeta(kbId, "built_at", "");

        log.info("索引已删除: kbId={}, fileDeleted={}", kbId, deleted);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("fileDeleted", deleted);
        return result;
    }

    /**
     * 使用 HNSW 索引搜索
     */
    public List<SearchResultEntity> searchWithIndex(String kbId, float[] queryVector, int topK) {
        String indexPath = INDEX_DIR + "/" + kbId + ".index";
        HnswIndex index = HnswIndex.load(indexPath);
        if (index == null || !index.isInitialized()) {
            log.warn("索引未找到或未初始化: kbId={}", kbId);
            return List.of();
        }

        List<HnswIndex.SearchResult> searchResults = index.search(queryVector, topK);
        if (searchResults.isEmpty()) {
            return List.of();
        }

        // 加载所有 chunk 用于填充内容
        List<KbChunkEntity> chunks = kbRepository.findChunkByKbId(kbId);
        Map<Integer, KbChunkEntity> chunkMap = new HashMap<>();
        for (int i = 0; i < chunks.size(); i++) {
            chunkMap.put(i, chunks.get(i));
        }

        return searchResults.stream()
                .map(sr -> {
                    KbChunkEntity chunk = chunkMap.get(sr.getId());
                    if (chunk == null) return null;
                    return SearchResultEntity.builder()
                            .chunkId(chunk.getId())
                            .docId(chunk.getDocId())
                            .filename(extractFilename(chunk))
                            .content(chunk.getContent())
                            .score(sr.getScore())
                            .metadata(parseMetadata(chunk.getMetadata()))
                            .build();
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    /**
     * 反序列化向量（ByteBuffer 小端序，与 KbServiceCase.serializeEmbedding 互逆）
     */
    private float[] deserializeVector(byte[] data) {
        if (data == null || data.length == 0) {
            return null;
        }
        int floatCount = data.length / 4;
        float[] result = new float[floatCount];
        java.nio.ByteBuffer buffer = java.nio.ByteBuffer.wrap(data);
        buffer.order(java.nio.ByteOrder.LITTLE_ENDIAN);
        for (int i = 0; i < floatCount; i++) {
            result[i] = buffer.getFloat();
        }
        return result;
    }

    /**
     * 序列化向量（小端序 float32，与 deserializeVector 互逆）
     */
    public static byte[] serializeVector(float[] vector) {
        if (vector == null) {
            return null;
        }
        java.nio.ByteBuffer buffer = java.nio.ByteBuffer.allocate(vector.length * 4);
        buffer.order(java.nio.ByteOrder.LITTLE_ENDIAN);
        for (float f : vector) {
            buffer.putFloat(f);
        }
        return buffer.array();
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> parseMetadata(String metadata) {
        if (metadata == null || metadata.isBlank()) {
            return Map.of();
        }
        try {
            return JSON.parseObject(metadata, Map.class);
        } catch (Exception e) {
            return Map.of();
        }
    }

    private String extractFilename(KbChunkEntity chunk) {
        if (chunk.getMetadata() != null) {
            try {
                Map<String, Object> meta = JSON.parseObject(chunk.getMetadata(), Map.class);
                Object filename = meta.get("filename");
                if (filename != null) return filename.toString();
            } catch (Exception ignored) {
            }
        }
        return chunk.getDocId();
    }
}
