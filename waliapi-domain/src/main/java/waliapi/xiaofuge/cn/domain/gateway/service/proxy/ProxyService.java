package waliapi.xiaofuge.cn.domain.gateway.service.proxy;

import org.springframework.stereotype.Component;

import waliapi.xiaofuge.cn.domain.channel.adapter.port.IChannelAdaptor;
import waliapi.xiaofuge.cn.domain.channel.model.entity.ChannelEntity;
import waliapi.xiaofuge.cn.domain.channel.model.valobj.DispatchResultVO;
import waliapi.xiaofuge.cn.domain.channel.service.IDispatcher;
import waliapi.xiaofuge.cn.domain.gateway.service.IGatewayService;
import waliapi.xiaofuge.cn.domain.gateway.model.entity.ProxyRequestEntity;
import waliapi.xiaofuge.cn.domain.gateway.model.entity.ProxyResponseEntity;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
/**
 * @author xiaofuge bugstack.cn @小傅哥
 */

@Slf4j
@Component
public class ProxyService implements IGatewayService {

    private final IDispatcher dispatcher;
    private final Map<String, IChannelAdaptor> adaptorMap = new ConcurrentHashMap<>();

    public ProxyService(IDispatcher dispatcher, List<IChannelAdaptor> adaptors) {
        this.dispatcher = dispatcher;
        for (IChannelAdaptor adaptor : adaptors) {
            adaptorMap.put(adaptor.getType(), adaptor);
        }
    }

    public ProxyResponseEntity forward(ProxyRequestEntity request) {
        long start = System.currentTimeMillis();
        DispatchResultVO dispatchResult = dispatcher.dispatch(request.getModel());
        ChannelEntity channel = dispatchResult.getChannel();

        // Rewrite model in request body if mapped
        request.setModel(dispatchResult.getUpstreamModel());

        IChannelAdaptor adaptor = adaptorMap.get(channel.getType());
        if (adaptor == null) {
            return ProxyResponseEntity.builder()
                    .success(false)
                    .errorMessage("No adaptor for channel type: " + channel.getType())
                    .build();
        }

        ProxyResponseEntity response = adaptor.forward(channel, request);
        response.setDurationMs(System.currentTimeMillis() - start);
        response.setChannelId(channel.getId());
        response.setChannelName(channel.getName());
        response.setUpstreamModel(dispatchResult.getUpstreamModel());
        return response;
    }

    public void forwardStream(ProxyRequestEntity request,
                               Consumer<String> onChunk,
                               Consumer<Throwable> onError,
                               Runnable onComplete) {
        DispatchResultVO dispatchResult = dispatcher.dispatch(request.getModel());
        ChannelEntity channel = dispatchResult.getChannel();
        request.setModel(dispatchResult.getUpstreamModel());

        IChannelAdaptor adaptor = adaptorMap.get(channel.getType());
        if (adaptor == null) {
            onError.accept(new RuntimeException("No adaptor for channel type: " + channel.getType()));
            return;
        }

        adaptor.forwardStream(channel, request, onChunk, onError, onComplete);
    }
}
