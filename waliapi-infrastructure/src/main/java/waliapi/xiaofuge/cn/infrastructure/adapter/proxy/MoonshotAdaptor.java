package waliapi.xiaofuge.cn.infrastructure.adapter.proxy;

import org.springframework.stereotype.Component;

import okhttp3.Request;
import waliapi.xiaofuge.cn.domain.channel.model.entity.ChannelEntity;
import waliapi.xiaofuge.cn.domain.gateway.model.entity.ProxyRequestEntity;

@Component
public class MoonshotAdaptor extends BaseHttpAdaptor {

    @Override
    public String getType() {
        return "moonshot";
    }

    @Override
    protected String buildUrl(ChannelEntity channel, ProxyRequestEntity request) {
        return channel.getBaseUrl() + "/chat/completions";
    }

    @Override
    protected void customizeRequest(ChannelEntity channel, ProxyRequestEntity request, Request.Builder builder) {
        // No special customization for Moonshot
    }
}
