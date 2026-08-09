package waliapi.xiaofuge.cn.infrastructure.dao.po;

import lombok.Data;

@Data
public class WikiPagePO {
    private String id;
    private String projectId;
    private String path;
    private String title;
    private String pageType;
    private String contentHash;
    private Long tokenCount;
    private String wikilinks;
    private String frontmatter;
    private String tags;
    private String status;
    private String content;
    private String createdAt;
    private String updatedAt;
    private String embeddingStatus;
    private String embeddingModel;
    private byte[] embedding;
}
