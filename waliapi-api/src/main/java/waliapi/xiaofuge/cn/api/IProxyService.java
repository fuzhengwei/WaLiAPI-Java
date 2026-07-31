package waliapi.xiaofuge.cn.api;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
public interface IProxyService {
    Object forward(String body, HttpServletRequest request, HttpServletResponse response);
    void forwardStream(String body, HttpServletRequest request, HttpServletResponse response);
}
