package waliapi.xiaofuge.cn.infrastructure.dao.po;

import lombok.Data;

@Data
public class WikiIngestTaskPO {
    private String id;
    private String projectId;
    private String sourceId;
    private String taskType;
    private String status;
    private Integer progress;
    private Integer totalSteps;
    private Integer doneSteps;
    private String resultJson;
    private String errorMessage;
    private String createdAt;
    private String startedAt;
    private String completedAt;
}
