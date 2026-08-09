package waliapi.xiaofuge.cn.api.dto;

import lombok.Data;

@Data
public class CreateWikiProjectDTO {
    private String name;
    private String description;
    private String ingestModel;
    private String chatModel;
    private String ingestChannelId;
    private String chatChannelId;
    private String schemaText;
}
