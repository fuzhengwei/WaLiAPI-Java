package waliapi.xiaofuge.cn.domain.wiki.model.entity;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class WikiGraphEdgeEntity {
    private String id;
    private String projectId;
    private String sourcePage;
    private String targetPage;
    private String edgeType;
    private Double weight;
    private String createdAt;
}
