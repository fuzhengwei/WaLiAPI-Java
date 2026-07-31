package waliapi.xiaofuge.cn.domain.gateway.service;

import waliapi.xiaofuge.cn.domain.gateway.model.entity.ProxyRequestEntity;
import waliapi.xiaofuge.cn.domain.gateway.model.entity.ProxyResponseEntity;

import java.util.function.Consumer;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
public interface IGatewayService {
    ProxyResponseEntity forward(ProxyRequestEntity request);
    void forwardStream(ProxyRequestEntity request,
                       Consumer<String> onChunk,
                       Consumer<Throwable> onError,
                       Runnable onComplete);
}
