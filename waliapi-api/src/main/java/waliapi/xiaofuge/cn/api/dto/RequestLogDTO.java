package waliapi.xiaofuge.cn.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;
/**
 * @author xiaofuge bugstack.cn @小傅哥
 */

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RequestLogDTO {
    private String id;
    private Long seq;
    private String apiKeyId;
    private String apiKeyName;
    private String channelId;
    private String channelName;
    private String model;
    private String upstreamModel;
    private String mode;
    private Integer statusCode;
    private Long promptTokens;
    private Long completionTokens;
    private Long totalTokens;
    private Long durationMs;
    private String errorMessage;
    private Boolean isStream;
    private Boolean isRetry;
    private String riskLevel;
    private Integer riskScore;
    private String riskSummary;
    private String securityAction;
    private Boolean sanitized;
    private String blockedReason;
    private String traceId;
    private String requestBody;
    private String responseChoices;
    private String createdAt;
}
