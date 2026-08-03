package waliapi.xiaofuge.cn.domain.channel.adapter.port;

import waliapi.xiaofuge.cn.domain.channel.model.entity.ChannelEntity;
import waliapi.xiaofuge.cn.domain.gateway.model.entity.ProxyRequestEntity;
import waliapi.xiaofuge.cn.domain.gateway.model.entity.ProxyResponseEntity;
import java.util.function.Consumer;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
public interface IChannelAdaptor {
    String getType();
    ProxyResponseEntity forward(ChannelEntity channel, ProxyRequestEntity request);
    void forwardStream(ChannelEntity channel, ProxyRequestEntity request, Consumer<String> onChunk, Consumer<Throwable> onError, Runnable onComplete);
    boolean test(ChannelEntity channel);
}
