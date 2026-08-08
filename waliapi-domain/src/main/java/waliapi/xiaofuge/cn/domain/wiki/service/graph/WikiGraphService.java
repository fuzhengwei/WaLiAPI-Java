package waliapi.xiaofuge.cn.domain.wiki.service.graph;

import lombok.extern.slf4j.Slf4j;
import waliapi.xiaofuge.cn.domain.wiki.adapter.port.IWikiRepository;
import waliapi.xiaofuge.cn.domain.wiki.model.entity.WikiGraphDataEntity;
import waliapi.xiaofuge.cn.domain.wiki.model.entity.WikiGraphEdgeEntity;
import waliapi.xiaofuge.cn.domain.wiki.model.entity.WikiPageEntity;
import waliapi.xiaofuge.cn.domain.wiki.service.IWikiGraphService;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Wiki 图谱服务实现
 * <p>
 * 从页面的 wikilinks 构建节点-边图谱，用于前端可视化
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
        List<WikiPageEntity> pages = wikiRepository.findPagesByProjectId(projectId);
        List<WikiGraphEdgeEntity> edges = wikiRepository.findGraphEdgesByProjectId(projectId);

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
            String key = edge.getSourcePage() + "->" + edge.getTargetPage();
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

    @Override
    public void rebuildGraph(String projectId) {
        wikiRepository.deleteGraphEdgesByProjectId(projectId);

        List<WikiPageEntity> pages = wikiRepository.findPagesByProjectId(projectId);
        Map<String, String> titleToPath = new HashMap<>();

        for (WikiPageEntity page : pages) {
            if (page.getTitle() != null && page.getPath() != null) {
                titleToPath.put(page.getTitle().toLowerCase(), page.getPath());
            }
        }

        String now = java.time.OffsetDateTime.now().toString();

        for (WikiPageEntity page : pages) {
            if (page.getWikilinks() == null || page.getWikilinks().isEmpty()) continue;

            String[] links = page.getWikilinks().split(",");
            for (String link : links) {
                String targetTitle = link.trim().toLowerCase();
                String targetPath = titleToPath.getOrDefault(targetTitle, link.trim());

                WikiGraphEdgeEntity edge = WikiGraphEdgeEntity.builder()
                        .id(UUID.randomUUID().toString())
                        .projectId(projectId)
                        .sourcePage(page.getPath())
                        .targetPage(targetPath)
                        .edgeType("wikilink")
                        .weight(1.0)
                        .createdAt(now)
                        .build();
                wikiRepository.saveGraphEdge(edge);
            }
        }

        log.info("Wiki 图谱重建完成: projectId={}, pages={}, edges rebuilt", projectId, pages.size());
    }

    @Override
    public void updateGraphForPage(String projectId, String pagePath, List<String> wikilinks) {
        // 删除该页面作为 source 的所有旧边
        wikiRepository.deleteGraphEdgesBySourcePage(projectId, pagePath);

        if (wikilinks == null || wikilinks.isEmpty()) return;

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

            WikiGraphEdgeEntity edge = WikiGraphEdgeEntity.builder()
                    .id(UUID.randomUUID().toString())
                    .projectId(projectId)
                    .sourcePage(pagePath)
                    .targetPage(targetPath)
                    .edgeType("wikilink")
                    .weight(1.0)
                    .createdAt(now)
                    .build();
            newEdges.add(edge);
        }

        // 批量保存新边
        for (WikiGraphEdgeEntity edge : newEdges) {
            wikiRepository.saveGraphEdge(edge);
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
}
