package waliapi.xiaofuge.cn.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiKeyStatsDTO {
    private String apiKeyId;
    private String apiKeyName;
    private long totalCalls;
    private long successCalls;
    private long failedCalls;
    private long totalTokens;
    private double avgDurationMs;
}
