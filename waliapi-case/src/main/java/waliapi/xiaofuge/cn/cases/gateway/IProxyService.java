package waliapi.xiaofuge.cn.cases.gateway;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 代理转发应用服务契约。
 * <p>
 * 位于应用层（而非 api 层），因其依赖 Servlet 容器类型用于 SSE 流式响应；
 * api 层保持技术中立，仅承载纯业务 DTO 契约。
 *
 * @author xiaofuge bugstack.cn @小傅哥
 */
public interface IProxyService {
    Object forward(String body, HttpServletRequest request, HttpServletResponse response);
    void forwardStream(String body, HttpServletRequest request, HttpServletResponse response);
}
