package waliapi.xiaofuge.cn.domain.gateway.service;

import waliapi.xiaofuge.cn.domain.gateway.model.entity.ProxyRequestEntity;
import waliapi.xiaofuge.cn.domain.gateway.model.entity.ProxyResponseEntity;

import java.util.function.Consumer;

/**
 * 网关代理服务接口
 */
public interface IGatewayService {
    ProxyResponseEntity forward(ProxyRequestEntity request);
    void forwardStream(ProxyRequestEntity request,
                       Consumer<String> onChunk,
                       Consumer<Throwable> onError,
                       Runnable onComplete);
}
