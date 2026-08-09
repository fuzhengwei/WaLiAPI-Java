package waliapi.xiaofuge.cn.domain.wiki.service.search;

import lombok.extern.slf4j.Slf4j;
import waliapi.xiaofuge.cn.domain.knowledge.adapter.port.IEmbedderPort;
import waliapi.xiaofuge.cn.domain.wiki.adapter.repository.IWikiRepository;
import waliapi.xiaofuge.cn.domain.wiki.model.entity.WikiPageEntity;
import waliapi.xiaofuge.cn.domain.wiki.model.entity.WikiSearchResultEntity;
import waliapi.xiaofuge.cn.domain.wiki.service.IWikiSearchService;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Wiki 搜索服务实现 V2
 * <p>
 * 三层搜索策略：
 * 1. FULLTEXT (BM25) 关键词搜索 — 基础，快速
 * 2. 向量语义搜索 — 深度理解（需要 embedding 就绪）
 * 3. 混合融合排序 — RRF (Reciprocal Rank Fusion)
 * <p>
 * 回退策略：FTS 不可用 → LIKE 模糊匹配；向量不可用 → 仅用关键词结果
 *
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
public class WikiSearchService implements IWikiSearchService {

    private final IWikiRepository wikiRepository;
    private final IEmbedderPort embedder;
    private final String embeddingModel;

    public WikiSearchService(IWikiRepository wikiRepository, IEmbedderPort embedder) {
        this(wikiRepository, embedder, "text-embedding-3-small");
    }

    public WikiSearchService(IWikiRepository wikiRepository, IEmbedderPort embedder, String embeddingModel) {
        this.wikiRepository = wikiRepository;
        this.embedder = embedder;
        this.embeddingModel = embeddingModel;
    }

    @Override
    public List<WikiSearchResultEntity> search(String projectId, String query, int limit) {
        return search(projectId, query, limit, "hybrid");
    }

    /**
     * 搜索重载：支持指定搜索模式
     *
     * @param mode keyword | vector | hybrid
     */
    public List<WikiSearchResultEntity> search(String projectId, String query, int limit, String mode) {
        if (query == null || query.trim().isEmpty()) {
            return List.of();
        }

        String trimmedQuery = query.trim();

        if ("vector".equalsIgnoreCase(mode)) {
            return vectorSearch(projectId, trimmedQuery, limit);
        } else if ("keyword".equalsIgnoreCase(mode)) {
            return keywordSearch(projectId, trimmedQuery, limit);
        } else {
            // hybrid (default)
            return hybridSearch(projectId, trimmedQuery, limit);
        }
    }

    // ==================== Hybrid Search ====================

    private List<WikiSearchResultEntity> hybridSearch(String projectId, String query, int limit) {
        // 1. 关键词搜索（取更多结果用于融合）
        List<WikiSearchResultEntity> keywordResults = keywordSearch(projectId, query, limit * 3);

        // 2. 向量搜索
        List<WikiSearchResultEntity> vectorResults;
        try {
            vectorResults = vectorSearch(projectId, query, limit * 3);
        } catch (Exception e) {
            log.warn("Wiki 向量搜索失败，仅使用关键词结果: {}", e.getMessage());
            vectorResults = List.of();
        }

        // 3. RRF 融合排序
        List<WikiSearchResultEntity> fused = rrfFuse(keywordResults, vectorResults, 60);

        return fused.size() > limit ? fused.subList(0, limit) : fused;
    }

    // ==================== Keyword Search (FTS + LIKE fallback) ====================

    private List<WikiSearchResultEntity> keywordSearch(String projectId, String query, int limit) {
        List<WikiPageEntity> dbResults = null;

        // 优先使用 FULLTEXT 搜索
        try {
            String ftsQuery = buildFtsQuery(query);
            dbResults = wikiRepository.ftsSearchPages(projectId, ftsQuery, limit);
            if (dbResults == null || dbResults.isEmpty()) {
                log.debug("FTS 无结果，回退到 LIKE: query={}", query);
                dbResults = null;
            }
        } catch (Exception e) {
            log.warn("FTS 搜索失败，回退到 LIKE: {}", e.getMessage());
            dbResults = null;
        }

        // FTS 无结果或报错时，回退到 LIKE
        if (dbResults == null || dbResults.isEmpty()) {
            String pattern = "%" + query + "%";
            dbResults = wikiRepository.searchPagesByTitleOrPath(projectId, pattern, limit);
        }

        String lowerQuery = query.toLowerCase();

        return dbResults.stream()
                .map(page -> {
                    double score = computeKeywordScore(page, lowerQuery);
                    String snippet = extractSnippet(page.getContent(), lowerQuery, 200);
                    return WikiSearchResultEntity.builder()
                            .pageId(page.getId())
                            .path(page.getPath())
                            .title(page.getTitle())
                            .score(score)
                            .snippet(snippet)
                            .pageType(page.getPageType())
                            .searchMode("keyword")
                            .build();
                })
                .filter(r -> r.getScore() > 0)
                .sorted(Comparator.comparingDouble(WikiSearchResultEntity::getScore).reversed())
                .limit(limit)
                .collect(Collectors.toList());
    }

    // ==================== Vector Search ====================

    /** 向量搜索最大页面数（防止实时 embedding 过慢） */
    private static final int MAX_VECTOR_SCAN_PAGES = 50;

    private List<WikiSearchResultEntity> vectorSearch(String projectId, String query, int limit) {
        if (embedder == null) {
            log.warn("Embedder 未配置，向量搜索降级为关键词搜索");
            return keywordSearch(projectId, query, limit);
        }

        // 1. 生成查询向量
        float[] queryVec;
        try {
            queryVec = embedder.embed(query, embeddingModel);
        } catch (Exception e) {
            log.warn("查询向量生成失败，降级为关键词搜索: {}", e.getMessage());
            return keywordSearch(projectId, query, limit);
        }

        // 2. 获取所有页面
        List<WikiPageEntity> pages = wikiRepository.findPagesByProjectId(projectId);
        if (pages.isEmpty()) {
            return List.of();
        }

        // 限制扫描页面数，优先按标题相关性排序
        String lowerQuery = query.toLowerCase();
        pages = pages.stream()
                .sorted(Comparator.comparingInt((WikiPageEntity p) -> {
                    int score = 0;
                    if (p.getTitle() != null && p.getTitle().toLowerCase().contains(lowerQuery)) score -= 10;
                    if (p.getPath() != null && p.getPath().toLowerCase().contains(lowerQuery)) score -= 5;
                    return score;
                }).reversed())
                .limit(MAX_VECTOR_SCAN_PAGES)
                .collect(Collectors.toList());

        // 3. 计算相似度：优先使用预计算 embedding，未就绪时回退到实时 embedding
        List<WikiSearchResultEntity> results = new ArrayList<>();
        int cached = 0, realtime = 0;

        for (WikiPageEntity page : pages) {
            if (page.getContent() == null || page.getContent().isEmpty()) continue;
            try {
                float[] pageVec;

                // 优先使用预计算的 embedding（避免每次搜索都调 API）
                if ("done".equals(page.getEmbeddingStatus()) && page.getEmbedding() != null) {
                    pageVec = deserializeEmbedding(page.getEmbedding());
                    cached++;
                } else {
                    // 回退：实时生成 embedding
                    String contentForEmbedding = truncateForEmbedding(page.getContent(), 2000);
                    pageVec = embedder.embed(contentForEmbedding, embeddingModel);
                    realtime++;
                }

                double similarity = cosineSimilarity(queryVec, pageVec);
                if (similarity > 0.3) {
                    String snippet = extractSnippet(page.getContent(), lowerQuery, 200);
                    results.add(WikiSearchResultEntity.builder()
                            .pageId(page.getId())
                            .path(page.getPath())
                            .title(page.getTitle())
                            .score(similarity)
                            .snippet(snippet)
                            .pageType(page.getPageType())
                            .searchMode("vector")
                            .build());
                }
            } catch (Exception e) {
                log.warn("页面 embedding 失败: path={}, error={}", page.getPath(), e.getMessage());
            }
        }

        if (cached + realtime > 0) {
            log.debug("Wiki 向量搜索完成: {} 页面 (缓存={}, 实时={})", cached + realtime, cached, realtime);
        }

        return results.stream()
                .sorted(Comparator.comparingDouble(WikiSearchResultEntity::getScore).reversed())
                .limit(limit)
                .collect(Collectors.toList());
    }

    /**
     * 将 byte[] 反序列化为 float[] embedding 向量（小端序）
     * 与 IndexService.serializeVector/deserializeVector 保持一致
     */
    private float[] deserializeEmbedding(byte[] bytes) {
        if (bytes == null || bytes.length == 0) return new float[0];
        int floatCount = bytes.length / 4;
        float[] vec = new float[floatCount];
        java.nio.ByteBuffer bb = java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        for (int i = 0; i < floatCount; i++) {
            vec[i] = bb.getFloat();
        }
        return vec;
    }

    // ==================== RRF Fusion ====================

    /**
     * Reciprocal Rank Fusion
     * 融合关键词和向量搜索结果
     *
     * @param k RRF 参数（通常 60），控制排名位置的平滑程度
     */
    private List<WikiSearchResultEntity> rrfFuse(List<WikiSearchResultEntity> keywordResults,
                                                  List<WikiSearchResultEntity> vectorResults,
                                                  int k) {
        Map<String, WikiSearchResultEntity> pageMap = new HashMap<>();
        Map<String, Double> rrfScore = new HashMap<>();

        // 关键词排名
        for (int i = 0; i < keywordResults.size(); i++) {
            WikiSearchResultEntity r = keywordResults.get(i);
            String key = r.getPath();
            pageMap.putIfAbsent(key, r);
            rrfScore.merge(key, 1.0 / (k + i + 1), Double::sum);
        }

        // 向量排名
        for (int i = 0; i < vectorResults.size(); i++) {
            WikiSearchResultEntity r = vectorResults.get(i);
            String key = r.getPath();
            pageMap.putIfAbsent(key, r);
            rrfScore.merge(key, 1.0 / (k + i + 1), Double::sum);
        }

        return rrfScore.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .map(e -> {
                    WikiSearchResultEntity r = pageMap.get(e.getKey());
                    return WikiSearchResultEntity.builder()
                            .pageId(r.getPageId())
                            .path(r.getPath())
                            .title(r.getTitle())
                            .score(e.getValue())
                            .snippet(r.getSnippet())
                            .pageType(r.getPageType())
                            .searchMode("hybrid")
                            .build();
                })
                .collect(Collectors.toList());
    }

    // ==================== Scoring & Utilities ====================

    /**
     * 关键词评分：标题权重 > 路径 > 内容
     */
    private double computeKeywordScore(WikiPageEntity page, String lowerQuery) {
        double score = 0;
        String title = page.getTitle() != null ? page.getTitle().toLowerCase() : "";
        String path = page.getPath() != null ? page.getPath().toLowerCase() : "";
        String content = page.getContent() != null ? page.getContent().toLowerCase() : "";

        if (title.contains(lowerQuery)) {
            score += 3.0;
        }
        if (path.contains(lowerQuery)) {
            score += 2.0;
        }
        if (content.contains(lowerQuery)) {
            score += 1.0;
            int count = countOccurrences(content, lowerQuery);
            score += Math.min(count * 0.1, 1.0);
        }

        // tag 匹配加分
        if (page.getTags() != null) {
            String tags = page.getTags().toLowerCase();
            if (tags.contains(lowerQuery)) {
                score += 1.5;
            }
        }

        return score;
    }

    /**
     * 构建 FULLTEXT BOOLEAN MODE 查询
     * 将用户输入拆分为词，每个词加 + 前缀
     */
    private String buildFtsQuery(String query) {
        // 去除 FULLTEXT 特殊字符
        String cleaned = query.replaceAll("[+\\-~<>()\"*]", " ").trim();
        if (cleaned.isEmpty()) {
            return query;
        }

        List<String> terms = new ArrayList<>();

        for (String word : cleaned.split("\\s+")) {
            if (word.isEmpty()) continue;

            // 检查是否包含 CJK 字符
            boolean hasCjk = false;
            for (int i = 0; i < word.length(); i++) {
                char c = word.charAt(i);
                if (c >= '\u4e00' && c <= '\u9fff') {
                    hasCjk = true;
                    break;
                }
            }

            if (hasCjk) {
                // CJK bigram: 将连续的 CJK 字符两两组合作为搜索词
                // 例如 "知识图谱" → "知识" + "识图" + "图谱"
                for (int i = 0; i < word.length() - 1; i++) {
                    char c1 = word.charAt(i);
                    char c2 = word.charAt(i + 1);
                    if (c1 >= '\u4e00' && c1 <= '\u9fff'
                            && c2 >= '\u4e00' && c2 <= '\u9fff') {
                        terms.add("+" + c1 + c2);
                    }
                }
                // 单个 CJK 字符也加入（ngram 索引支持单字匹配）
                if (word.length() == 1 && word.charAt(0) >= '\u4e00' && word.charAt(0) <= '\u9fff') {
                    terms.add("+" + word);
                }
            } else {
                // 英文/数字整词
                terms.add("+" + word);
            }
        }

        return terms.isEmpty() ? cleaned : String.join(" ", terms);
    }

    private String truncateForEmbedding(String text, int maxLen) {
        if (text == null || text.length() <= maxLen) return text;
        return text.substring(0, maxLen);
    }

    private double cosineSimilarity(float[] a, float[] b) {
        if (a == null || b == null || a.length != b.length) return 0;
        double dot = 0, normA = 0, normB = 0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }
        if (normA == 0 || normB == 0) return 0;
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    private int countOccurrences(String text, String sub) {
        int count = 0;
        int idx = 0;
        while ((idx = text.indexOf(sub, idx)) != -1) {
            count++;
            idx += sub.length();
        }
        return count;
    }

    private String extractSnippet(String content, String query, int maxLen) {
        if (content == null || content.isEmpty()) return "";
        int idx = content.toLowerCase().indexOf(query);
        if (idx < 0) {
            return content.length() > maxLen ? content.substring(0, maxLen) + "..." : content;
        }
        int start = Math.max(0, idx - maxLen / 3);
        int end = Math.min(content.length(), start + maxLen);
        String snippet = content.substring(start, end);
        if (start > 0) snippet = "..." + snippet;
        if (end < content.length()) snippet = snippet + "...";
        return snippet;
    }
}
