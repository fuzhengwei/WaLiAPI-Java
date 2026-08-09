package waliapi.xiaofuge.cn.domain.wiki.service.graph;

import lombok.extern.slf4j.Slf4j;
import waliapi.xiaofuge.cn.domain.wiki.adapter.repository.IWikiRepository;
import waliapi.xiaofuge.cn.domain.wiki.model.entity.WikiGraphDataEntity;
import waliapi.xiaofuge.cn.domain.wiki.model.entity.WikiGraphEdgeEntity;
import waliapi.xiaofuge.cn.domain.wiki.model.entity.WikiPageEntity;
import waliapi.xiaofuge.cn.domain.wiki.service.IWikiGraphService;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Wiki 图谱服务实现 V2
 * <p>
 * 改进点：
 * 1. 多种边类型：wikilink / tag_share / same_type / reference
 * 2. 子图查询 API（以指定节点为中心，N-hop 邻居）
 * 3. 图谱统计 API（节点数、边数、连通分量、密度）
 * 4. 增量更新优化（批量插入）
 * 5. 按边类型筛选
 *
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
public class WikiGraphService implements IWikiGraphService {

    private final IWikiRepository wikiRepository;

    public WikiGraphService(IWikiRepository wikiRepository) {
        this.wikiRepository = wikiRepository;
    }

    @Override
    public WikiGraphDataEntity buildGraph(String projectId) {
        return buildGraph(projectId, null);
    }

    @Override
    public WikiGraphDataEntity buildGraph(String projectId, String edgeTypeFilter) {
        List<WikiPageEntity> pages = wikiRepository.findPagesByProjectId(projectId);
        List<WikiGraphEdgeEntity> edges = edgeTypeFilter != null
                ? wikiRepository.findGraphEdgesByProjectIdAndEdgeType(projectId, edgeTypeFilter)
                : wikiRepository.findGraphEdgesByProjectId(projectId);

        // 社区检测（为节点分配社区ID）
        Map<String, Integer> communityMap = computeCommunities(pages, edges);

        // 构建节点
        Map<String, Integer> linkCountMap = new HashMap<>();
        for (WikiGraphEdgeEntity edge : edges) {
            linkCountMap.merge(edge.getSourcePage(), 1, Integer::sum);
            linkCountMap.merge(edge.getTargetPage(), 1, Integer::sum);
        }

        List<WikiGraphDataEntity.GraphNode> nodes = pages.stream()
                .map(page -> WikiGraphDataEntity.GraphNode.builder()
                        .id(page.getPath())
                        .label(page.getTitle())
                        .path(page.getPath())
                        .nodeType(page.getPageType() != null ? page.getPageType() : "note")
                        .linkCount(linkCountMap.getOrDefault(page.getPath(), 0))
                        .build())
                .collect(Collectors.toList());

        // 构建边（去重）
        Set<String> seenEdges = new HashSet<>();
        List<WikiGraphDataEntity.GraphEdge> graphEdges = new ArrayList<>();
        for (WikiGraphEdgeEntity edge : edges) {
            String key = edge.getSourcePage() + "->" + edge.getTargetPage() + ":" + edge.getEdgeType();
            if (seenEdges.add(key)) {
                graphEdges.add(WikiGraphDataEntity.GraphEdge.builder()
                        .source(edge.getSourcePage())
                        .target(edge.getTargetPage())
                        .edgeType(edge.getEdgeType())
                        .weight(edge.getWeight())
                        .build());
            }
        }

        return WikiGraphDataEntity.builder()
                .nodes(nodes)
                .edges(graphEdges)
                .build();
    }

    /**
     * 构建子图：以指定页面为中心，N-hop 邻居
     */
    public WikiGraphDataEntity buildSubGraph(String projectId, String centerPath, int depth) {
        List<WikiPageEntity> pages = wikiRepository.findPagesByProjectId(projectId);
        List<WikiGraphEdgeEntity> allEdges = wikiRepository.findGraphEdgesByProjectId(projectId);

        // 构建邻接表
        Map<String, Set<String>> adjacency = new HashMap<>();
        Map<String, WikiGraphEdgeEntity> edgeMap = new HashMap<>();

        for (WikiGraphEdgeEntity edge : allEdges) {
            adjacency.computeIfAbsent(edge.getSourcePage(), k -> new HashSet<>()).add(edge.getTargetPage());
            adjacency.computeIfAbsent(edge.getTargetPage(), k -> new HashSet<>()).add(edge.getSourcePage());
            edgeMap.put(edge.getSourcePage() + "->" + edge.getTargetPage(), edge);
            edgeMap.put(edge.getTargetPage() + "->" + edge.getSourcePage(), edge);
        }

        // BFS 遍历 N-hop
        Set<String> visited = new HashSet<>();
        Queue<String[]> queue = new LinkedList<>();
        queue.add(new String[]{centerPath, "0"});
        visited.add(centerPath);

        Set<String> subNodePaths = new HashSet<>();
        subNodePaths.add(centerPath);

        List<WikiGraphEdgeEntity> subEdges = new ArrayList<>();

        while (!queue.isEmpty()) {
            String[] current = queue.poll();
            String node = current[0];
            int currentDepth = Integer.parseInt(current[1]);

            if (currentDepth >= depth) continue;

            Set<String> neighbors = adjacency.getOrDefault(node, Collections.emptySet());
            for (String neighbor : neighbors) {
                if (!visited.contains(neighbor)) {
                    visited.add(neighbor);
                    subNodePaths.add(neighbor);
                    queue.add(new String[]{neighbor, String.valueOf(currentDepth + 1)});

                    // 添加边
                    WikiGraphEdgeEntity edge = edgeMap.get(node + "->" + neighbor);
                    if (edge != null && !subEdges.contains(edge)) {
                        subEdges.add(edge);
                    }
                }
            }
        }

        // 构建子图节点
        Map<String, Integer> linkCountMap = new HashMap<>();
        for (WikiGraphEdgeEntity edge : subEdges) {
            linkCountMap.merge(edge.getSourcePage(), 1, Integer::sum);
            linkCountMap.merge(edge.getTargetPage(), 1, Integer::sum);
        }

        List<WikiGraphDataEntity.GraphNode> nodes = pages.stream()
                .filter(p -> subNodePaths.contains(p.getPath()))
                .map(page -> WikiGraphDataEntity.GraphNode.builder()
                        .id(page.getPath())
                        .label(page.getTitle())
                        .path(page.getPath())
                        .nodeType(page.getPageType() != null ? page.getPageType() : "note")
                        .linkCount(linkCountMap.getOrDefault(page.getPath(), 0))
                        .build())
                .collect(Collectors.toList());

        List<WikiGraphDataEntity.GraphEdge> graphEdges = subEdges.stream()
                .map(edge -> WikiGraphDataEntity.GraphEdge.builder()
                        .source(edge.getSourcePage())
                        .target(edge.getTargetPage())
                        .edgeType(edge.getEdgeType())
                        .weight(edge.getWeight())
                        .build())
                .collect(Collectors.toList());

        return WikiGraphDataEntity.builder()
                .nodes(nodes)
                .edges(graphEdges)
                .build();
    }

    /**
     * 图谱统计信息
     */
    public Map<String, Object> getGraphStats(String projectId) {
        List<WikiPageEntity> pages = wikiRepository.findPagesByProjectId(projectId);
        List<WikiGraphEdgeEntity> edges = wikiRepository.findGraphEdgesByProjectId(projectId);

        Map<String, Object> stats = new LinkedHashMap<>();

        stats.put("nodeCount", pages.size());
        stats.put("edgeCount", edges.size());

        // 边类型分布
        Map<String, Long> edgeTypeDist = edges.stream()
                .collect(Collectors.groupingBy(
                        e -> e.getEdgeType() != null ? e.getEdgeType() : "unknown",
                        Collectors.counting()));
        stats.put("edgeTypes", edgeTypeDist);

        // 节点类型分布
        Map<String, Long> nodeTypeDist = pages.stream()
                .collect(Collectors.groupingBy(
                        p -> p.getPageType() != null ? p.getPageType() : "note",
                        Collectors.counting()));
        stats.put("nodeTypes", nodeTypeDist);

        // 连通分量数
        stats.put("connectedComponents", countConnectedComponents(pages, edges));

        // 平均度数
        double avgDegree = pages.isEmpty() ? 0 : (2.0 * edges.size() / pages.size());
        stats.put("avgDegree", Math.round(avgDegree * 100) / 100.0);

        // 图密度
        int maxEdges = pages.size() * (pages.size() - 1) / 2;
        double density = maxEdges > 0 ? (double) edges.size() / maxEdges : 0;
        stats.put("density", Math.round(density * 10000) / 10000.0);

        // 孤立节点数
        Set<String> connectedPaths = new HashSet<>();
        for (WikiGraphEdgeEntity edge : edges) {
            connectedPaths.add(edge.getSourcePage());
            connectedPaths.add(edge.getTargetPage());
        }
        long isolatedNodes = pages.stream()
                .filter(p -> !connectedPaths.contains(p.getPath()))
                .count();
        stats.put("isolatedNodes", isolatedNodes);

        return stats;
    }

    /**
     * 计算连通分量数（Union-Find）
     */
    private int countConnectedComponents(List<WikiPageEntity> pages, List<WikiGraphEdgeEntity> edges) {
        Map<String, String> parent = new HashMap<>();
        for (WikiPageEntity page : pages) {
            parent.put(page.getPath(), page.getPath());
        }

        for (WikiGraphEdgeEntity edge : edges) {
            union(parent, edge.getSourcePage(), edge.getTargetPage());
        }

        Set<String> roots = new HashSet<>();
        for (WikiPageEntity page : pages) {
            roots.add(find(parent, page.getPath()));
        }

        return roots.size();
    }

    private String find(Map<String, String> parent, String x) {
        String root = parent.getOrDefault(x, x);
        if (root == null) {
            root = x;
            parent.put(x, x);
        }
        while (!root.equals(x)) {
            String next = parent.get(root);
            if (next == null) {
                next = root;
            }
            parent.put(x, next); // path compression
            x = root;
            root = next;
        }
        return x;
    }

    private void union(Map<String, String> parent, String a, String b) {
        String ra = find(parent, a);
        String rb = find(parent, b);
        if (!ra.equals(rb)) {
            parent.put(ra, rb);
        }
    }

    // ==================== Graph Rebuild ====================

    @Override
    public void rebuildGraph(String projectId) {
        // 1. 删除所有边
        wikiRepository.deleteGraphEdgesByProjectId(projectId);

        List<WikiPageEntity> pages = wikiRepository.findPagesByProjectId(projectId);
        String now = java.time.OffsetDateTime.now().toString();

        // 2. 重建 wikilink 边
        List<WikiGraphEdgeEntity> wikilinkEdges = buildWikilinkEdges(projectId, pages, now);

        // 3. 构建 tag_share 边
        List<WikiGraphEdgeEntity> tagShareEdges = buildTagShareEdges(projectId, pages, now);

        // 4. 构建 same_type 边
        List<WikiGraphEdgeEntity> sameTypeEdges = buildSameTypeEdges(projectId, pages, now);

        // 5. 构建 reference 边
        List<WikiGraphEdgeEntity> referenceEdges = buildReferenceEdges(projectId, pages, now);

        // 6. 批量保存所有边
        List<WikiGraphEdgeEntity> allEdges = new ArrayList<>();
        allEdges.addAll(wikilinkEdges);
        allEdges.addAll(tagShareEdges);
        allEdges.addAll(sameTypeEdges);
        allEdges.addAll(referenceEdges);

        // 分批保存（避免单次 SQL 过长）
        int batchSize = 500;
        for (int i = 0; i < allEdges.size(); i += batchSize) {
            int end = Math.min(i + batchSize, allEdges.size());
            wikiRepository.saveGraphEdgeBatch(allEdges.subList(i, end));
        }

        // 7. 同步 FTS 表
        wikiRepository.deleteFtsByProjectId(projectId);
        for (WikiPageEntity page : pages) {
            wikiRepository.syncFtsPage(page.getId(), projectId, page.getTitle(),
                    page.getPath(), page.getContent(), page.getTags());
        }

        log.info("Wiki 图谱重建完成: projectId={}, pages={}, wikilink={}, tag_share={}, same_type={}, reference={}",
                projectId, pages.size(), wikilinkEdges.size(), tagShareEdges.size(), sameTypeEdges.size(), referenceEdges.size());
    }

    // ==================== Edge Builders ====================

    private List<WikiGraphEdgeEntity> buildWikilinkEdges(String projectId, List<WikiPageEntity> pages, String now) {
        Map<String, String> titleToPath = new HashMap<>();
        for (WikiPageEntity page : pages) {
            if (page.getTitle() != null && page.getPath() != null) {
                titleToPath.put(page.getTitle().toLowerCase(), page.getPath());
            }
        }

        List<WikiGraphEdgeEntity> edges = new ArrayList<>();
        for (WikiPageEntity page : pages) {
            if (page.getWikilinks() == null || page.getWikilinks().isEmpty()) continue;

            String[] links = page.getWikilinks().split(",");
            for (String link : links) {
                String targetTitle = link.trim().toLowerCase();
                String targetPath = titleToPath.getOrDefault(targetTitle, link.trim());

                edges.add(WikiGraphEdgeEntity.builder()
                        .id(UUID.randomUUID().toString())
                        .projectId(projectId)
                        .sourcePage(page.getPath())
                        .targetPage(targetPath)
                        .edgeType("wikilink")
                        .weight(1.0)
                        .createdAt(now)
                        .build());
            }
        }
        return edges;
    }

    /**
     * 构建标签共享边：两个页面有相同 tag 则建边
     */
    private List<WikiGraphEdgeEntity> buildTagShareEdges(String projectId, List<WikiPageEntity> pages, String now) {
        // 按标签分组
        Map<String, List<WikiPageEntity>> tagToPages = new HashMap<>();
        for (WikiPageEntity page : pages) {
            if (page.getTags() == null || page.getTags().isEmpty()) continue;
            String[] tags = page.getTags().split(",");
            for (String tag : tags) {
                String trimmed = tag.trim().replaceAll("[\\[\\]\"]", "").toLowerCase();
                if (!trimmed.isEmpty()) {
                    tagToPages.computeIfAbsent(trimmed, k -> new ArrayList<>()).add(page);
                }
            }
        }

        // 每个标签下，所有页面对两两建边
        List<WikiGraphEdgeEntity> edges = new ArrayList<>();
        Set<String> seen = new HashSet<>();

        for (List<WikiPageEntity> taggedPages : tagToPages.values()) {
            if (taggedPages.size() < 2) continue;
            for (int i = 0; i < taggedPages.size(); i++) {
                for (int j = i + 1; j < taggedPages.size(); j++) {
                    String pathA = taggedPages.get(i).getPath();
                    String pathB = taggedPages.get(j).getPath();
                    String key = pathA.compareTo(pathB) < 0 ? pathA + "|" + pathB : pathB + "|" + pathA;
                    if (seen.add(key)) {
                        edges.add(WikiGraphEdgeEntity.builder()
                                .id(UUID.randomUUID().toString())
                                .projectId(projectId)
                                .sourcePage(pathA)
                                .targetPage(pathB)
                                .edgeType("tag_share")
                                .weight(0.8)
                                .createdAt(now)
                                .build());
                    }
                }
            }
        }
        return edges;
    }

    /**
     * 构建同类页面边：相同 page_type 的页面互连
     */
    private List<WikiGraphEdgeEntity> buildSameTypeEdges(String projectId, List<WikiPageEntity> pages, String now) {
        Map<String, List<WikiPageEntity>> typeToPages = pages.stream()
                .filter(p -> p.getPageType() != null)
                .collect(Collectors.groupingBy(WikiPageEntity::getPageType));

        List<WikiGraphEdgeEntity> edges = new ArrayList<>();
        for (List<WikiPageEntity> typePages : typeToPages.values()) {
            if (typePages.size() < 2 || typePages.size() > 50) continue; // 避免过度连接
            for (int i = 0; i < typePages.size(); i++) {
                for (int j = i + 1; j < typePages.size(); j++) {
                    edges.add(WikiGraphEdgeEntity.builder()
                            .id(UUID.randomUUID().toString())
                            .projectId(projectId)
                            .sourcePage(typePages.get(i).getPath())
                            .targetPage(typePages.get(j).getPath())
                            .edgeType("same_type")
                            .weight(0.3)
                            .createdAt(now)
                            .build());
                }
            }
        }
        return edges;
    }

    /**
     * 构建引用边：页面内容中提到另一个页面的标题
     */
    private List<WikiGraphEdgeEntity> buildReferenceEdges(String projectId, List<WikiPageEntity> pages, String now) {
        List<WikiGraphEdgeEntity> edges = new ArrayList<>();

        for (WikiPageEntity source : pages) {
            if (source.getContent() == null || source.getTitle() == null) continue;
            String contentLower = source.getContent().toLowerCase();

            for (WikiPageEntity target : pages) {
                if (target.getPath().equals(source.getPath())) continue;
                if (target.getTitle() == null || target.getTitle().length() < 3) continue;

                // 检查源页面内容是否提到目标页面标题
                if (contentLower.contains(target.getTitle().toLowerCase())) {
                    // 排除已有 wikilink 的
                    if (source.getWikilinks() != null &&
                        source.getWikilinks().toLowerCase().contains(target.getTitle().toLowerCase())) {
                        continue;
                    }

                    edges.add(WikiGraphEdgeEntity.builder()
                            .id(UUID.randomUUID().toString())
                            .projectId(projectId)
                            .sourcePage(source.getPath())
                            .targetPage(target.getPath())
                            .edgeType("reference")
                            .weight(0.5)
                            .createdAt(now)
                            .build());
                }
            }
        }
        return edges;
    }

    // ==================== Incremental Update ====================

    @Override
    public void updateGraphForPage(String projectId, String pagePath, List<String> wikilinks) {
        // 删除该页面作为 source 的所有旧边
        wikiRepository.deleteGraphEdgesBySourcePage(projectId, pagePath);

        // 查找所有页面建立 title → path 映射
        List<WikiPageEntity> pages = wikiRepository.findPagesByProjectId(projectId);
        Map<String, String> titleToPath = new HashMap<>();
        for (WikiPageEntity page : pages) {
            if (page.getTitle() != null && page.getPath() != null) {
                titleToPath.put(normalizeWikilink(page.getTitle()), page.getPath());
            }
        }

        String now = java.time.OffsetDateTime.now().toString();
        List<WikiGraphEdgeEntity> newEdges = new ArrayList<>();

        for (String link : wikilinks) {
            String normalized = normalizeWikilink(link);
            String targetPath = titleToPath.getOrDefault(normalized, link.trim());

            newEdges.add(WikiGraphEdgeEntity.builder()
                    .id(UUID.randomUUID().toString())
                    .projectId(projectId)
                    .sourcePage(pagePath)
                    .targetPage(targetPath)
                    .edgeType("wikilink")
                    .weight(1.0)
                    .createdAt(now)
                    .build());
        }

        // 批量保存新边
        if (!newEdges.isEmpty()) {
            wikiRepository.saveGraphEdgeBatch(newEdges);
        }

        // 同步 FTS 表
        WikiPageEntity updatedPage = pages.stream()
                .filter(p -> pagePath.equals(p.getPath()))
                .findFirst()
                .orElse(null);
        if (updatedPage != null) {
            wikiRepository.syncFtsPage(updatedPage.getId(), projectId, updatedPage.getTitle(),
                    updatedPage.getPath(), updatedPage.getContent(), updatedPage.getTags());
        }

        log.info("Wiki 图谱增量更新: projectId={}, page={}, newEdges={}", projectId, pagePath, newEdges.size());
    }

    /**
     * 规范化 wikilink 文本（与 Rust 端 normalize_wikilink 对齐）
     */
    private String normalizeWikilink(String link) {
        if (link == null) return "";
        return link.trim()
                .replaceAll("\\s+", " ")
                .toLowerCase();
    }

    // ==================== Graph Insights ====================

    /**
     * 图谱洞察：发现惊喜连接和知识空白
     */
    @Override
    public Map<String, Object> getGraphInsights(String projectId) {
        List<WikiPageEntity> pages = wikiRepository.findPagesByProjectId(projectId);
        List<WikiGraphEdgeEntity> edges = wikiRepository.findGraphEdgesByProjectId(projectId);

        Map<String, Object> insights = new LinkedHashMap<>();

        // 1. 惊喜连接：不同类型页面之间的连接（非 same_type 边）
        List<Map<String, Object>> surprisingConnections = new ArrayList<>();
        Map<String, String> pathToType = pages.stream()
                .collect(Collectors.toMap(
                        WikiPageEntity::getPath,
                        p -> p.getPageType() != null ? p.getPageType() : "note",
                        (a, b) -> a));

        for (WikiGraphEdgeEntity edge : edges) {
            String sourceType = pathToType.get(edge.getSourcePage());
            String targetType = pathToType.get(edge.getTargetPage());
            if (sourceType != null && targetType != null && !sourceType.equals(targetType)
                    && !"same_type".equals(edge.getEdgeType())) {
                Map<String, Object> conn = new LinkedHashMap<>();
                conn.put("source", edge.getSourcePage());
                conn.put("target", edge.getTargetPage());
                conn.put("sourceType", sourceType);
                conn.put("targetType", targetType);
                conn.put("edgeType", edge.getEdgeType());
                conn.put("weight", edge.getWeight());
                surprisingConnections.add(conn);
            }
        }
        // 限制返回数量
        if (surprisingConnections.size() > 20) {
            surprisingConnections = surprisingConnections.subList(0, 20);
        }
        insights.put("surprisingConnections", surprisingConnections);

        // 2. 知识空白：被引用但不存在页面的 wikilink
        Set<String> existingPaths = pages.stream()
                .map(WikiPageEntity::getPath)
                .collect(Collectors.toSet());
        Set<String> existingTitles = pages.stream()
                .map(p -> p.getTitle() != null ? p.getTitle().toLowerCase() : "")
                .collect(Collectors.toSet());

        List<Map<String, Object>> knowledgeGaps = new ArrayList<>();
        Set<String> seenGaps = new HashSet<>();
        for (WikiGraphEdgeEntity edge : edges) {
            if (!"wikilink".equals(edge.getEdgeType())) continue;
            if (!existingPaths.contains(edge.getTargetPage())
                    && !existingTitles.contains(edge.getTargetPage().toLowerCase())
                    && seenGaps.add(edge.getTargetPage())) {
                Map<String, Object> gap = new LinkedHashMap<>();
                gap.put("missingTitle", edge.getTargetPage());
                gap.put("referencedBy", edge.getSourcePage());
                knowledgeGaps.add(gap);
            }
        }
        if (knowledgeGaps.size() > 20) {
            knowledgeGaps = knowledgeGaps.subList(0, 20);
        }
        insights.put("knowledgeGaps", knowledgeGaps);

        // 3. 社区检测（简化版：基于连通分量的社区）
        List<Map<String, Object>> communities = detectCommunities(pages, edges);
        insights.put("communities", communities);

        // 4. Hub 页面（连接最多的页面）
        Map<String, Integer> degreeCount = new HashMap<>();
        for (WikiGraphEdgeEntity edge : edges) {
            degreeCount.merge(edge.getSourcePage(), 1, Integer::sum);
            degreeCount.merge(edge.getTargetPage(), 1, Integer::sum);
        }
        List<Map<String, Object>> hubs = degreeCount.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(10)
                .map(e -> {
                    Map<String, Object> hub = new LinkedHashMap<>();
                    hub.put("path", e.getKey());
                    hub.put("degree", e.getValue());
                    // Find title
                    pages.stream()
                            .filter(p -> e.getKey().equals(p.getPath()))
                            .findFirst()
                            .ifPresent(p -> hub.put("title", p.getTitle()));
                    return hub;
                })
                .collect(Collectors.toList());
        insights.put("hubs", hubs);

        return insights;
    }

    /**
     * 计算社区分配（简化版 Union-Find 连通分量）
     */
    private Map<String, Integer> computeCommunities(List<WikiPageEntity> pages,
                                                     List<WikiGraphEdgeEntity> edges) {
        Map<String, String> parent = new HashMap<>();
        for (WikiPageEntity page : pages) {
            parent.put(page.getPath(), page.getPath());
        }
        for (WikiGraphEdgeEntity edge : edges) {
            union(parent, edge.getSourcePage(), edge.getTargetPage());
        }

        Map<String, Integer> communityMap = new HashMap<>();
        Map<String, Integer> rootToCommunity = new HashMap<>();
        java.util.concurrent.atomic.AtomicInteger nextId = new java.util.concurrent.atomic.AtomicInteger(0);
        for (WikiPageEntity page : pages) {
            String root = find(parent, page.getPath());
            int commId = rootToCommunity.computeIfAbsent(root, k -> nextId.getAndIncrement());
            communityMap.put(page.getPath(), commId);
        }
        return communityMap;
    }

    /**
     * 简化社区检测：基于连通分量
     */
    private List<Map<String, Object>> detectCommunities(List<WikiPageEntity> pages,
                                                         List<WikiGraphEdgeEntity> edges) {
        // Union-Find
        Map<String, String> parent = new HashMap<>();
        for (WikiPageEntity page : pages) {
            parent.put(page.getPath(), page.getPath());
        }
        for (WikiGraphEdgeEntity edge : edges) {
            union(parent, edge.getSourcePage(), edge.getTargetPage());
        }

        // Group by root
        Map<String, List<String>> groups = new HashMap<>();
        for (WikiPageEntity page : pages) {
            String root = find(parent, page.getPath());
            groups.computeIfAbsent(root, k -> new ArrayList<>()).add(page.getPath());
        }

        // Build community info
        List<Map<String, Object>> communities = new ArrayList<>();
        int communityId = 0;
        for (List<String> members : groups.values()) {
            if (members.size() < 2) continue;
            Map<String, Object> comm = new LinkedHashMap<>();
            comm.put("id", communityId++);
            comm.put("size", members.size());
            comm.put("members", members.size() > 20 ? members.subList(0, 20) : members);
            communities.add(comm);
        }
        communities.sort((a, b) -> Integer.compare((Integer) b.get("size"), (Integer) a.get("size")));
        return communities;
    }
}
