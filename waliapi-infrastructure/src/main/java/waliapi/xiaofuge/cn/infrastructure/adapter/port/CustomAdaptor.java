package waliapi.xiaofuge.cn.infrastructure.adapter.port;

import org.springframework.stereotype.Component;

import okhttp3.Request;
import waliapi.xiaofuge.cn.domain.channel.model.entity.ChannelEntity;
import waliapi.xiaofuge.cn.domain.gateway.model.entity.ProxyRequestEntity;

import java.util.Map;
/**
 * @author xiaofuge bugstack.cn @小傅哥
 */

@Component
public class CustomAdaptor extends BaseHttpAdaptor {

    @Override
    public String getType() {
        return "custom";
    }

    @Override
    protected String buildUrl(ChannelEntity channel, ProxyRequestEntity request) {
        String path = "/chat/completions";
        Map<String, Object> config = channel.getConfig();
        if (config != null && config.get("path") != null) {
            path = (String) config.get("path");
        }
        return channel.getBaseUrl() + path;
    }

    @Override
    protected void customizeRequest(ChannelEntity channel, ProxyRequestEntity request, Request.Builder builder) {
        // Custom adaptor may have custom headers in config
        Map<String, Object> config = channel.getConfig();
        if (config != null) {
            Object customHeaders = config.get("headers");
            if (customHeaders instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, String> headers = (Map<String, String>) customHeaders;
                for (Map.Entry<String, String> entry : headers.entrySet()) {
                    builder.addHeader(entry.getKey(), entry.getValue());
                }
            }
        }
    }
}
