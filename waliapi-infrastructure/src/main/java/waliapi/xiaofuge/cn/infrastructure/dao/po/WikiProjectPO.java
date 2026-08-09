package waliapi.xiaofuge.cn.infrastructure.dao.po;

import lombok.Data;

@Data
public class WikiProjectPO {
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
