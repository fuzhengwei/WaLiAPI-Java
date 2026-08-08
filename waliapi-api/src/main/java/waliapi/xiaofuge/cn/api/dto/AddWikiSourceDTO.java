package waliapi.xiaofuge.cn.api.dto;

import lombok.Data;

@Data
public class AddWikiSourceDTO {
    private String sourceType;
    private String filename;
    private String filePath;
    private String sourceUrl;
    private String content;
}
