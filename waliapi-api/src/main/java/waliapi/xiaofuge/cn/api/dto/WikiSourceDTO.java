package waliapi.xiaofuge.cn.api.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class WikiSourceDTO {
    private String id;
    private String projectId;
    private String sourceType;
    private String filename;
    private String filePath;
    private String sourceUrl;
    private String contentHash;
    private Long fileSize;
    private String status;
    private Integer pageCount;
    private String errorMessage;
    private String createdAt;
    private String ingestedAt;
}
