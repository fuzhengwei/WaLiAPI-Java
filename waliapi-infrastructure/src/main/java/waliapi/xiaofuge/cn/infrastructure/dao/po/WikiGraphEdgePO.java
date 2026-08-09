package waliapi.xiaofuge.cn.infrastructure.dao.po;

import lombok.Data;

@Data
public class WikiGraphEdgePO {
    private String id;
    private String projectId;
    private String sourcePage;
    private String targetPage;
    private String edgeType;
    private Double weight;
    private String createdAt;
}
