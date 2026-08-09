package waliapi.xiaofuge.cn.trigger.filter;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import waliapi.xiaofuge.cn.trigger.http.admin.LoginController;

import java.io.IOException;

/**
 * 管理后台登录鉴权过滤器
 * 拦截 /api/v1/admin/** 和后台页面，未登录时返回 401 或重定向到登录页
 *
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
@Component
@Order(0)
public class LoginAuthFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;
        String path = httpRequest.getRequestURI();

        // 登录相关路径放行
        if (path.equals("/login.html")
                || path.equals("/api/v1/login")
                || path.equals("/api/v1/logout")
                || path.equals("/api/v1/auth/check")
                || path.startsWith("/css/")
                || path.startsWith("/js/")
                || path.startsWith("/favicon")) {
            chain.doFilter(request, response);
            return;
        }

        // 非 /api/v1/ 和非后台页面直接放行（如 /v1/ 网关 API、/health 等）
        if (!path.startsWith("/api/v1/") && !path.equals("/") && !path.equals("/index.html")) {
            chain.doFilter(request, response);
            return;
        }

        // 检查登录状态
        if (LoginController.isAuthenticated(httpRequest)) {
            chain.doFilter(request, response);
            return;
        }

        // 未登录处理
        if (path.equals("/") || path.equals("/index.html")) {
            // 页面请求 → 重定向到登录页
            httpResponse.sendRedirect("/login.html");
        } else {
            // API 请求 → 返回 401
            httpResponse.setStatus(401);
            httpResponse.setContentType("application/json");
            httpResponse.getWriter().write(
                    "{\"code\":\"0008\",\"info\":\"未登录或登录已过期\",\"data\":null}");
        }
    }
}
