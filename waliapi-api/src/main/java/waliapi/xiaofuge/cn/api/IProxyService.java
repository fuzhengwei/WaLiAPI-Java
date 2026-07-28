package waliapi.xiaofuge.cn.api;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 网关代理服务接口
 */
public interface IProxyService {
    Object forward(String body, HttpServletRequest request, HttpServletResponse response);
    void forwardStream(String body, HttpServletRequest request, HttpServletResponse response);
}
