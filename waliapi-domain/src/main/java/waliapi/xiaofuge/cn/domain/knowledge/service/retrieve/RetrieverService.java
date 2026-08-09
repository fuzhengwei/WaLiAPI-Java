package waliapi.xiaofuge.cn.domain.knowledge.service.retrieve;
import waliapi.xiaofuge.cn.domain.knowledge.service.IRetrieverService;

import lombok.extern.slf4j.Slf4j;
import waliapi.xiaofuge.cn.domain.knowledge.adapter.port.IEmbedderPort;
import waliapi.xiaofuge.cn.domain.knowledge.adapter.repository.IKbRepository;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.KbChunkEntity;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.SearchResultEntity;
import waliapi.xiaofuge.cn.domain.knowledge.service.IIndexService;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
public class RetrieverService implements IRetrieverService {

    private final IKbRepository kbRepository;
    private final IEmbedderPort embedder;
    private final IIndexService indexService;

    public RetrieverService(IKbRepository kbRepository, IEmbedderPort embedder, IIndexService indexService) {
        this.kbRepository = kbRepository;
        this.embedder = embedder;
        this.indexService = indexService;
    }

    /**
     * 向量搜索（余弦相似度）
     * 从指定知识库中搜索与查询向量最相似的分块
     *
     * @param kbId            知识库ID
     * @param queryEmbedding  查询向量
     * @param topK            返回结果数
     * @return 搜索结果列表
     */
    public List<SearchResultEntity> search(String kbId, float[] queryEmbedding, int topK) {
        log.info("向量搜索: kbId={}, topK={}", kbId, topK);

        // 优先使用 HNSW 索引搜索（性能优势明显）
        try {
            Map<String, String> indexMeta = kbRepository.findIndexMetaByKbId(kbId);
            if (indexMeta != null && "ready".equals(indexMeta.get("status"))) {
                List<SearchResultEntity> indexResults = indexService.searchWithIndex(kbId, queryEmbedding, topK);
                if (!indexResults.isEmpty()) {
                    log.info("HNSW 索引搜索命中: kbId={}, results={}", kbId, indexResults.size());
                    return indexResults;
                }
            }
        } catch (Exception e) {
            log.warn("HNSW 索引搜索失败，回退全量扫描: {}", e.getMessage());
        }

        // 回退：全量扫描
        List<KbChunkEntity> chunks = kbRepository.findChunkByKbId(kbId);
        if (chunks.isEmpty()) {
            return List.of();
        }

        // 计算余弦相似度并排序
        List<SearchResultEntity> results = new ArrayList<>();
        int nullEmbeddings = 0, mismatched = 0;
        for (KbChunkEntity chunk : chunks) {
            float[] chunkEmbedding = deserializeEmbedding(chunk.getEmbedding());
            if (chunkEmbedding == null) {
                nullEmbeddings++;
                continue;
            }
            if (chunkEmbedding.length != queryEmbedding.length) {
                mismatched++;
                continue;
            }

            float score = cosineSimilarity(queryEmbedding, chunkEmbedding);
            results.add(SearchResultEntity.builder()
                    .chunkId(chunk.getId())
                    .docId(chunk.getDocId())
                    .filename(extractFilename(chunk))
                    .content(chunk.getContent())
                    .score(score)
                    .metadata(parseMetadata(chunk.getMetadata()))
                    .build());
        }
        if (results.isEmpty()) {
            log.warn("向量搜索结果为空: totalChunks={}, nullEmbeddings={}, mismatched={}, queryDim={}",
                    chunks.size(), nullEmbeddings, mismatched, queryEmbedding.length);
        }

        // 按分数降序取 topK
        results.sort((a, b) -> Float.compare(b.getScore(), a.getScore()));
        return results.stream().limit(topK).collect(Collectors.toList());
    }

    /**
     * 关键词搜索（MySQL FULLTEXT ngram）
     * 利用 MySQL 的全文索引进行关键词匹配
     *
     * @param kbId  知识库ID
     * @param query 查询文本
     * @param topK  返回结果数
     * @return 搜索结果列表
     */
    public List<SearchResultEntity> keywordSearch(String kbId, String query, int topK) {
        log.info("关键词搜索: kbId={}, query={}, topK={}", kbId, query, topK);

        // 构建 FULLTEXT 查询
        String ftsQuery = buildFtsQuery(query);
        log.info("FTS查询: {}", ftsQuery);

        if (ftsQuery.isBlank()) {
            return List.of();
        }

        // 调用数据库 FULLTEXT 搜索
        List<KbChunkEntity> chunks = kbRepository.fulltextSearch(kbId, ftsQuery, topK);
        if (chunks.isEmpty()) {
            return List.of();
        }

        // 基于 BM25 相关性估算分数：利用内容长度和查询词命中位置
        return chunks.stream().map(chunk -> {
            float score = computeKeywordScore(query, chunk.getContent());
            return SearchResultEntity.builder()
                    .chunkId(chunk.getId())
                    .docId(chunk.getDocId())
                    .filename(extractFilename(chunk))
                    .content(chunk.getContent())
                    .score(score)
                    .metadata(parseMetadata(chunk.getMetadata()))
                    .build();
        }).collect(Collectors.toList());
    }

    /**
     * 混合搜索（加权合并）
     * 将向量搜索和关键词搜索的结果按权重合并
     *
     * @param kbId            知识库ID
     * @param query           查询文本
     * @param queryEmbedding  查询向量
     * @param topK            返回结果数
     * @param vectorWeight    向量搜索权重 (0-1)
     * @param keywordWeight   关键词搜索权重 (0-1)
     * @return 搜索结果列表
     */
    public List<SearchResultEntity> hybridSearch(String kbId, String query, float[] queryEmbedding,
                                                  int topK, float vectorWeight, float keywordWeight) {
        log.info("混合搜索: kbId={}, topK={}, vectorWeight={}, keywordWeight={}", kbId, topK, vectorWeight, keywordWeight);

        // 分别执行向量搜索和关键词搜索，各取 topK * 2 以提高召回率
        int expandK = Math.max(topK * 2, 10);
        List<SearchResultEntity> vectorResults = search(kbId, queryEmbedding, expandK);
        List<SearchResultEntity> keywordResults = keywordSearch(kbId, query, expandK);

        // 归一化分数
        normalizeScores(vectorResults);
        normalizeScores(keywordResults);

        // 按 chunkId 合并分数
        Map<String, SearchResultEntity> merged = new LinkedHashMap<>();
        for (SearchResultEntity r : vectorResults) {
            SearchResultEntity existing = merged.get(r.getChunkId());
            float weightedScore = r.getScore() * vectorWeight;
            if (existing == null) {
                existing = SearchResultEntity.builder()
                        .chunkId(r.getChunkId())
                        .docId(r.getDocId())
                        .filename(r.getFilename())
                        .content(r.getContent())
                        .score(weightedScore)
                        .metadata(r.getMetadata())
                        .build();
                merged.put(r.getChunkId(), existing);
            } else {
                existing.setScore(existing.getScore() + weightedScore);
            }
        }

        for (SearchResultEntity r : keywordResults) {
            SearchResultEntity existing = merged.get(r.getChunkId());
            float weightedScore = r.getScore() * keywordWeight;
            if (existing == null) {
                existing = SearchResultEntity.builder()
                        .chunkId(r.getChunkId())
                        .docId(r.getDocId())
                        .filename(r.getFilename())
                        .content(r.getContent())
                        .score(weightedScore)
                        .metadata(r.getMetadata())
                        .build();
                merged.put(r.getChunkId(), existing);
            } else {
                existing.setScore(existing.getScore() + weightedScore);
            }
        }

        // 排序并取 topK
        List<SearchResultEntity> results = new ArrayList<>(merged.values());
        results.sort((a, b) -> Float.compare(b.getScore(), a.getScore()));
        return results.stream().limit(topK).collect(Collectors.toList());
    }

    /**
     * 跨知识库搜索
     * 在所有知识库（或仅 MCP 知识库）中搜索
     *
     * @param queryEmbedding 查询向量
     * @param topK           每个知识库返回的结果数
     * @param mcpOnly        是否仅搜索 MCP 知识库
     * @return 搜索结果列表
     */
    public List<SearchResultEntity> searchAll(float[] queryEmbedding, int topK, boolean mcpOnly) {
        log.info("跨知识库搜索: topK={}, mcpOnly={}", topK, mcpOnly);

        List<SearchResultEntity> allResults = new ArrayList<>();

        // 查询所有知识库
        var allKbs = kbRepository.findAllKb();
        for (var kb : allKbs) {
            if (mcpOnly && kb.getStatus() != 1) {
                continue;
            }
            List<SearchResultEntity> kbResults = search(kb.getId(), queryEmbedding, topK);
            allResults.addAll(kbResults);
        }

        // 全局排序并取 topK
        allResults.sort((a, b) -> Float.compare(b.getScore(), a.getScore()));
        return allResults.stream().limit(topK).collect(Collectors.toList());
    }

    /**
     * 计算余弦相似度
     * cos(a, b) = (a · b) / (||a|| * ||b||)
     *
     * @param a 向量A
     * @param b 向量B
     * @return 余弦相似度 (-1 到 1)
     */
    public float cosineSimilarity(float[] a, float[] b) {
        if (a == null || b == null || a.length != b.length) {
            return 0f;
        }

        float dotProduct = 0f;
        float normA = 0f;
        float normB = 0f;

        for (int i = 0; i < a.length; i++) {
            dotProduct += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }

        if (normA == 0 || normB == 0) {
            return 0f;
        }

        return (float) (dotProduct / (Math.sqrt(normA) * Math.sqrt(normB)));
    }

    /**
     * 构建全文搜索查询
     * 对 CJK（中日韩）文本进行 bigram 分词
     *
     * @param query 原始查询
     * @return FULLTEXT 查询字符串
     */
    public String buildFtsQuery(String query) {
        if (query == null || query.isBlank()) {
            return "";
        }

        // MySQL ngram + BOOLEAN MODE：用 +term* 前缀通配匹配
        // 英文整词直接用 +word*，CJK 用 bigram +word*
        // 注意：通配符 * 通过 ${} 拼接到 SQL，查询串只含字母数字和 * + () 空格，无注入风险
        StringBuilder sb = new StringBuilder();
        int len = query.length();
        int i = 0;

        while (i < len) {
            char c = query.charAt(i);

            if (isCjkChar(c)) {
                if (i + 1 < len && isCjkChar(query.charAt(i + 1))) {
                    if (sb.length() > 0) sb.append(" ");
                    sb.append("+").append(c).append(query.charAt(i + 1)).append("*");
                    i += 2;
                } else {
                    if (sb.length() > 0) sb.append(" ");
                    sb.append("+").append(c).append("*");
                    i++;
                }
            } else if (Character.isLetterOrDigit(c)) {
                int start = i;
                while (i < len && Character.isLetterOrDigit(query.charAt(i))) {
                    i++;
                }
                String word = query.substring(start, i);
                if (sb.length() > 0) sb.append(" ");
                sb.append("+").append(word).append("*");
            } else {
                i++;
            }
        }

        return sb.toString();
    }

    // ==================== 私有方法 ====================

    /**
     * 反序列化嵌入向量（BLOB → float[]）
     * 使用小端序（LITTLE_ENDIAN），与 IndexService.deserializeVector / KbServiceCase.serializeEmbedding 保持一致
     */
    private float[] deserializeEmbedding(byte[] blob) {
        if (blob == null || blob.length == 0) {
            return null;
        }

        int floatCount = blob.length / 4;
        float[] result = new float[floatCount];
        ByteBuffer buffer = ByteBuffer.wrap(blob);
        buffer.order(ByteOrder.LITTLE_ENDIAN);
        for (int i = 0; i < floatCount; i++) {
            result[i] = buffer.getFloat();
        }
        return result;
    }

    /**
     * 归一化分数到 0-1 范围
     * 当只有一个结果时（range=0），给该结果赋 1.0 分数
     */
    private void normalizeScores(List<SearchResultEntity> results) {
        if (results.isEmpty()) {
            return;
        }
        float maxScore = results.stream().map(SearchResultEntity::getScore).max(Float::compare).orElse(0f);
        float minScore = results.stream().map(SearchResultEntity::getScore).min(Float::compare).orElse(0f);
        float range = maxScore - minScore;
        if (range > 0) {
            for (SearchResultEntity r : results) {
                r.setScore((r.getScore() - minScore) / range);
            }
        } else {
            // range=0 时所有分数相同，统一赋 1.0
            for (SearchResultEntity r : results) {
                r.setScore(1.0f);
            }
        }
    }

    /**
     * 计算关键词相关性分数（简化 BM25 估算）
     * 基于查询词在内容中的命中次数、命中位置（标题/开头权重更高）
     */
    private float computeKeywordScore(String query, String content) {
        if (query == null || content == null || content.isEmpty()) {
            return 0.5f;
        }
        String lowerContent = content.toLowerCase();
        String lowerQuery = query.toLowerCase();
        int hits = 0;
        int earlyHits = 0;

        // 英文整词匹配
        String[] words = lowerQuery.split("\\s+");
        for (String word : words) {
            if (word.length() < 2) continue;
            int idx = lowerContent.indexOf(word);
            while (idx >= 0) {
                hits++;
                if (idx < 200) earlyHits++;
                idx = lowerContent.indexOf(word, idx + word.length());
            }
        }

        // CJK bigram 匹配
        for (int i = 0; i < lowerQuery.length() - 1; i++) {
            char c1 = lowerQuery.charAt(i);
            char c2 = lowerQuery.charAt(i + 1);
            if (isCjkChar(c1) && isCjkChar(c2)) {
                String bigram = "" + c1 + c2;
                int idx = lowerContent.indexOf(bigram);
                while (idx >= 0) {
                    hits++;
                    if (idx < 200) earlyHits++;
                    idx = lowerContent.indexOf(bigram, idx + 2);
                }
            }
        }

        if (hits == 0) return 0.3f;
        // 命中次数 + 早期命中加权
        float score = Math.min(1.0f, 0.4f + hits * 0.08f + earlyHits * 0.05f);
        return score;
    }

    /**
     * 判断是否为 CJK 字符
     */
    private boolean isCjkChar(char c) {
        return (c >= 0x4E00 && c <= 0x9FFF) ||
                (c >= 0x3040 && c <= 0x30FF) ||
                (c >= 0xAC00 && c <= 0xD7AF);
    }

    /**
     * 从分块中提取文件名
     */
    private String extractFilename(KbChunkEntity chunk) {
        if (chunk.getMetadata() != null) {
            Map<String, Object> meta = parseMetadata(chunk.getMetadata());
            Object filePath = meta.get("filePath");
            if (filePath != null) {
                String path = filePath.toString();
                int lastSlash = path.lastIndexOf('/');
                return lastSlash >= 0 ? path.substring(lastSlash + 1) : path;
            }
        }
        return chunk.getDocId();
    }

    /**
     * 解析元数据 JSON 字符串
     */
    @SuppressWarnings("unchecked")
    private Map<String, Object> parseMetadata(String json) {
        if (json == null || json.isBlank()) {
            return Collections.emptyMap();
        }
        try {
            return com.alibaba.fastjson.JSON.parseObject(json, Map.class);
        } catch (Exception e) {
            log.warn("解析元数据失败: {}", e.getMessage());
            return Collections.emptyMap();
        }
    }
}
