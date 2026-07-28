package waliapi.xiaofuge.cn.infrastructure.adapter.proxy;

import org.springframework.stereotype.Component;

import okhttp3.Request;
import waliapi.xiaofuge.cn.domain.channel.model.entity.ChannelEntity;
import waliapi.xiaofuge.cn.domain.gateway.model.entity.ProxyRequestEntity;

@Component
public class GeminiAdaptor extends BaseHttpAdaptor {

    @Override
    public String getType() {
        return "gemini";
    }

    @Override
    protected String buildUrl(ChannelEntity channel, ProxyRequestEntity request) {
        return channel.getBaseUrl() + "/models/" + request.getModel() + ":generateContent?key=" + channel.getApiKey();
    }

    @Override
    protected void customizeRequest(ChannelEntity channel, ProxyRequestEntity request, Request.Builder builder) {
        // Gemini uses API key in URL, remove Authorization header
        builder.removeHeader("Authorization");
    }
}
