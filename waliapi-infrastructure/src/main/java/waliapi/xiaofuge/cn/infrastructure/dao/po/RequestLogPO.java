package waliapi.xiaofuge.cn.infrastructure.dao.po;

import lombok.Data;

@Data
public class RequestLogPO {
    private String id;
    private String apiKeyId;
    private String apiKeyName;
    private String channelId;
    private String channelName;
    private String model;
    private String upstreamModel;
    private String protocolType;
    private Boolean stream;
    private Integer statusCode;
    private Long promptTokens;
    private Long completionTokens;
    private Long totalTokens;
    private Long durationMs;
    private String riskLevel;
    private String clientIp;
    private String errorMessage;
    private String createdAt;
}
