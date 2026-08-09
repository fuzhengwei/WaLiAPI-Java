package waliapi.xiaofuge.cn.api.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class WikiPageDTO {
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
}
