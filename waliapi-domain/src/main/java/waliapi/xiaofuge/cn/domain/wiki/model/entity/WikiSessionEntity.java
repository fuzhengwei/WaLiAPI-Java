package waliapi.xiaofuge.cn.domain.wiki.model.entity;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class WikiSessionEntity {
    private String id;
    private String projectId;
    private String role;
    private String content;
    private String sourcesJson;
    private String model;
    private Long tokensUsed;
    private String createdAt;
}
