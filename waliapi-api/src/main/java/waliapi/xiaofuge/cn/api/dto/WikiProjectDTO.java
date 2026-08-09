package waliapi.xiaofuge.cn.api.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class WikiProjectDTO {
    private String id;
    private String name;
    private String description;
    private Integer status;
    private String schemaText;
    private String wikiDir;
    private String ingestModel;
    private String chatModel;
    private String ingestChannelId;
    private String chatChannelId;
    private Integer mcpEnabled;
    private Integer sourceCount;
    private Integer pageCount;
    private String lastIngestAt;
    private String lastLintAt;
    private String createdAt;
    private String updatedAt;
}
