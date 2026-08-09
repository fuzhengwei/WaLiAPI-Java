package waliapi.xiaofuge.cn.domain.wiki.model.entity;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class WikiPageEntity {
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
