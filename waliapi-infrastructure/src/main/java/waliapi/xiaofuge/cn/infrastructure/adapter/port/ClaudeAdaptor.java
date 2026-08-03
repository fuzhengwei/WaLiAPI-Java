package waliapi.xiaofuge.cn.infrastructure.adapter.port;

import org.springframework.stereotype.Component;

import okhttp3.Request;
import waliapi.xiaofuge.cn.domain.channel.model.entity.ChannelEntity;
import waliapi.xiaofuge.cn.domain.gateway.model.entity.ProxyRequestEntity;
/**
 * @author xiaofuge bugstack.cn @小傅哥
 */

@Component
public class ClaudeAdaptor extends BaseHttpAdaptor {

    @Override
    public String getType() {
        return "claude";
    }

    @Override
    protected String buildUrl(ChannelEntity channel, ProxyRequestEntity request) {
        return channel.getBaseUrl() + "/v1/messages";
    }

    @Override
    protected void customizeRequest(ChannelEntity channel, ProxyRequestEntity request, Request.Builder builder) {
        // Remove standard Authorization header, use x-api-key instead
        builder.removeHeader("Authorization");
        builder.addHeader("x-api-key", channel.getApiKey());
        builder.addHeader("anthropic-version", "2023-06-01");
    }
}
