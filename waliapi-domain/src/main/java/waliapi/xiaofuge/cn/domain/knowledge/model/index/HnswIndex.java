package waliapi.xiaofuge.cn.domain.knowledge.model.index;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.io.*;
import java.util.*;
import java.util.stream.Collectors;

/**
 * HNSW (Hierarchical Navigable Small World) 向量索引
 * 对应 Rust 版 index.rs
 * <p>
 * 轻量实现：为每个节点选取最近的 M 个邻居，搜索时从入口点扩展。
 * 支持 build / search / save / load。
 */
@Slf4j
public class HnswIndex implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final int dim;
    private final int maxM;
    private final int efConstruction;
    private final int efSearch;
    private final List<IndexNode> nodes;
    private int entryPoint;
    private boolean initialized;

    @Data
    public static class IndexNode implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        private int id;              // chunk 在 chunks 列表中的索引
        private float[] vector;
        private List<Integer> neighbours;
    }

    @Data
    public static class SearchResult implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        private final int id;
        private final float score;

        public SearchResult(int id, float score) {
            this.id = id;
            this.score = score;
        }
    }

    public HnswIndex(int dim, int maxM, int efConstruction, int efSearch) {
        this.dim = dim;
        this.maxM = maxM;
        this.efConstruction = efConstruction;
        this.efSearch = efSearch;
        this.nodes = new ArrayList<>();
        this.entryPoint = -1;
        this.initialized = false;
    }

    /**
     * 构建索引
     *
     * @param ids     chunk 索引列表（在 chunks 列表中的位置）
     * @param vectors 对应的向量列表
     */
    public void build(List<Integer> ids, List<float[]> vectors) {
        if (ids.size() != vectors.size()) {
            throw new IllegalArgumentException("ids 和 vectors 数量不匹配");
        }
        if (ids.isEmpty()) {
            return;
        }

        nodes.clear();
        for (int i = 0; i < ids.size(); i++) {
            IndexNode node = new IndexNode();
            node.setId(ids.get(i));
            node.setVector(vectors.get(i));
            node.setNeighbours(new ArrayList<>());
            nodes.add(node);
        }

        // 为每个节点找最近的 M 个邻居
        for (int i = 0; i < nodes.size(); i++) {
            IndexNode current = nodes.get(i);
            List<NeighborCandidate> candidates = new ArrayList<>();

            for (int j = 0; j < nodes.size(); j++) {
                if (i == j) continue;
                float dist = cosineDistance(current.getVector(), nodes.get(j).getVector());
                candidates.add(new NeighborCandidate(j, dist));
            }

            // 取最近的 M 个
            candidates.sort(Comparator.comparingDouble(NeighborCandidate::getDistance));
            List<Integer> neighbours = candidates.stream()
                    .limit(maxM)
                    .map(NeighborCandidate::getIndex)
                    .collect(Collectors.toList());
            current.setNeighbours(neighbours);
        }

        entryPoint = 0;
        initialized = true;
        log.info("HNSW 索引构建完成: {} 个节点, dim={}, maxM={}", nodes.size(), dim, maxM);
    }

    /**
     * 搜索最相似的 K 个节点
     *
     * @param queryVector 查询向量
     * @param topK        返回数量
     * @return 搜索结果列表（id + score）
     */
    public List<SearchResult> search(float[] queryVector, int topK) {
        if (!initialized || nodes.isEmpty()) {
            return List.of();
        }

        // 从入口点开始 BFS 搜索
        Set<Integer> visited = new HashSet<>();
        PriorityQueue<NeighborCandidate> candidates = new PriorityQueue<>(
                Comparator.comparingDouble(NeighborCandidate::getDistance));
        PriorityQueue<NeighborCandidate> results = new PriorityQueue<>(
                Comparator.comparingDouble(NeighborCandidate::getDistance).reversed());

        // 从入口点开始
        float entryDist = cosineDistance(queryVector, nodes.get(entryPoint).getVector());
        candidates.add(new NeighborCandidate(entryPoint, entryDist));
        visited.add(entryPoint);

        int ef = Math.max(efSearch, topK);

        while (!candidates.isEmpty()) {
            NeighborCandidate current = candidates.poll();

            // 如果结果集已满且当前距离大于最远结果，跳过
            if (results.size() >= ef && current.getDistance() > results.peek().getDistance()) {
                continue;
            }

            results.add(current);
            if (results.size() > ef) {
                results.poll(); // 移除最远的
            }

            // 扩展邻居
            IndexNode node = nodes.get(current.getIndex());
            for (int neighbourIdx : node.getNeighbours()) {
                if (!visited.contains(neighbourIdx)) {
                    visited.add(neighbourIdx);
                    float dist = cosineDistance(queryVector, nodes.get(neighbourIdx).getVector());
                    candidates.add(new NeighborCandidate(neighbourIdx, dist));
                }
            }
        }

        // 返回 topK 个最近的结果
        return results.stream()
                .sorted(Comparator.comparingDouble(NeighborCandidate::getDistance))
                .limit(topK)
                .map(c -> new SearchResult(nodes.get(c.getIndex()).getId(), 1.0f - (float) c.getDistance()))
                .collect(Collectors.toList());
    }

    /**
     * 余弦距离 = 1 - 余弦相似度
     */
    private float cosineDistance(float[] a, float[] b) {
        if (a.length != b.length) {
            throw new IllegalArgumentException("向量维度不匹配: " + a.length + " vs " + b.length);
        }
        float dot = 0, normA = 0, normB = 0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }
        float denom = (float) (Math.sqrt(normA) * Math.sqrt(normB));
        if (denom == 0) return 1.0f;
        return 1.0f - (dot / denom);
    }

    /**
     * 保存索引到文件
     */
    public void save(String path) {
        File file = new File(path);
        file.getParentFile().mkdirs();
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(file))) {
            oos.writeObject(this);
            log.info("HNSW 索引已保存: {}", path);
        } catch (IOException e) {
            log.error("HNSW 索引保存失败: {}", path, e);
        }
    }

    /**
     * 从文件加载索引
     */
    public static HnswIndex load(String path) {
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(path))) {
            HnswIndex index = (HnswIndex) ois.readObject();
            log.info("HNSW 索引已加载: {}", path);
            return index;
        } catch (Exception e) {
            log.error("HNSW 索引加载失败: {}", path, e);
            return null;
        }
    }

    public boolean isInitialized() {
        return initialized;
    }

    public int size() {
        return nodes.size();
    }

    /**
     * 邻居候选（内部辅助类）
     */
    @Data
    private static class NeighborCandidate {
        private final int index;
        private final double distance;

        public NeighborCandidate(int index, double distance) {
            this.index = index;
            this.distance = distance;
        }
    }
}
