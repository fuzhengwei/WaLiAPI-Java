package waliapi.xiaofuge.cn.domain.channel.model.entity;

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
public class ChannelStatsEntity {
    private String channelId;
    private String channelName;
    private long totalCalls;
    private long successCalls;
    private long failedCalls;
    private long totalTokens;
    private double avgDurationMs;
}
