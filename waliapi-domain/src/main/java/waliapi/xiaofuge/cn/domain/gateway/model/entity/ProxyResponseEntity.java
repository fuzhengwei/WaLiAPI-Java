package waliapi.xiaofuge.cn.domain.gateway.model.entity;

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
public class ProxyResponseEntity {
    private int statusCode;
    private String body;
    private boolean success;
    private String errorMessage;
    private long promptTokens;
    private long completionTokens;
    private long totalTokens;
    private long durationMs;
    private String channelId;
    private String channelName;
    private String upstreamModel;
    private boolean retry;
}
