package waliapi.xiaofuge.cn.infrastructure.adapter.proxy;

import org.springframework.stereotype.Component;

import okhttp3.Request;
import waliapi.xiaofuge.cn.domain.channel.model.entity.ChannelEntity;
import waliapi.xiaofuge.cn.domain.gateway.model.entity.ProxyRequestEntity;

@Component
public class OllamaAdaptor extends BaseHttpAdaptor {

    @Override
    public String getType() {
        return "ollama";
    }

    @Override
    protected String buildUrl(ChannelEntity channel, ProxyRequestEntity request) {
        return channel.getBaseUrl() + "/chat/completions";
    }

    @Override
    protected void customizeRequest(ChannelEntity channel, ProxyRequestEntity request, Request.Builder builder) {
        // Ollama typically doesn't need Authorization header, remove it
        builder.removeHeader("Authorization");
    }
}
