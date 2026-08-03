package waliapi.xiaofuge.cn.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
/**
 * @author xiaofuge bugstack.cn @小傅哥
 */

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardStatsDTO {
    private long totalRequests;
    private long totalTokens;
    private long totalErrors;
    private double avgDurationMs;
    private int activeChannels;
    private int activeApiKeys;
    private int healthScore;
    private String healthBadge;
}
