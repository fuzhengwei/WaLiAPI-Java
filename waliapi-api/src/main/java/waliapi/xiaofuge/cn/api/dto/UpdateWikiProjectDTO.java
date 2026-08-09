package waliapi.xiaofuge.cn.api.dto;

import lombok.Data;

@Data
public class UpdateWikiProjectDTO {
    private String name;
    private String description;
    private Integer status;
    private String schemaText;
    private String ingestModel;
    private String chatModel;
    private String ingestChannelId;
    private String chatChannelId;
    private Integer mcpEnabled;
}
