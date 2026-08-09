package waliapi.xiaofuge.cn.domain.wiki.model.entity;

import lombok.Builder;
import lombok.Data;
import java.util.List;

@Data
@Builder
public class WikiGraphDataEntity {
    private List<GraphNode> nodes;
    private List<GraphEdge> edges;

    @Data
    @Builder
    public static class GraphNode {
        private String id;
        private String label;
        private String path;
        private String nodeType;
        private Integer linkCount;
        /** 社区ID */
        private Integer community;
    }

    @Data
    @Builder
    public static class GraphEdge {
        private String source;
        private String target;
        private String edgeType;
        private Double weight;
    }
}
