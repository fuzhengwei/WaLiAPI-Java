package waliapi.xiaofuge.cn.infrastructure.dao.po;

import lombok.Data;

@Data
public class WikiSourcePO {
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
    private String content;
}
