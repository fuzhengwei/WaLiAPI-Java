package waliapi.xiaofuge.cn.infrastructure.dao.po;

import lombok.Data;

@Data
public class WikiSessionPO {
    private String id;
    private String projectId;
    private String role;
    private String content;
    private String sourcesJson;
    private String model;
    private Long tokensUsed;
    private String createdAt;
}
