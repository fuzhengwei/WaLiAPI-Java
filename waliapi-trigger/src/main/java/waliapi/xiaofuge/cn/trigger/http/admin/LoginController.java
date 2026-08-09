package waliapi.xiaofuge.cn.trigger.http.admin;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import waliapi.xiaofuge.cn.api.response.Response;
import waliapi.xiaofuge.cn.types.enums.ResponseCode;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;
import java.util.UUID;

/**
 * 登录控制器 — 提供 /api/v1/login 和 /api/v1/logout 接口
 *
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
@RestController
@RequestMapping("/api/v1")
public class LoginController {

    private static final String ADMIN_USER = "admin";
    private static final String ADMIN_PASS = "admin";
    private static final String COOKIE_NAME = "waliapi_admin_token";
    private static final String TOKEN_VALUE = "admin-logged-in-" + UUID.randomUUID();

    @PostMapping("/login")
    public Response<Map<String, Object>> login(@RequestBody Map<String, String> body,
                                                HttpServletResponse response) {
        String username = body.get("username");
        String password = body.get("password");

        if (ADMIN_USER.equals(username) && ADMIN_PASS.equals(password)) {
            Cookie cookie = new Cookie(COOKIE_NAME, TOKEN_VALUE);
            cookie.setPath("/");
            cookie.setHttpOnly(true);
            cookie.setMaxAge(7 * 24 * 60 * 60); // 7天
            response.addCookie(cookie);

            log.info("管理员登录成功, username={}", username);
            return Response.success(Map.of(
                    "username", username,
                    "role", "admin"
            ));
        }

        log.warn("登录失败, username={}", username);
        return Response.fail(ResponseCode.UNAUTHORIZED, "用户名或密码错误");
    }

    @PostMapping("/logout")
    public Response<Boolean> logout(HttpServletRequest request, HttpServletResponse response) {
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if (COOKIE_NAME.equals(cookie.getName())) {
                    cookie.setValue(null);
                    cookie.setPath("/");
                    cookie.setMaxAge(0);
                    response.addCookie(cookie);
                }
            }
        }
        log.info("管理员登出成功");
        return Response.success(true);
    }

    @GetMapping("/auth/check")
    public Response<Map<String, Object>> checkAuth(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if (COOKIE_NAME.equals(cookie.getName()) && TOKEN_VALUE.equals(cookie.getValue())) {
                    return Response.success(Map.of(
                            "username", "admin",
                            "role", "admin",
                            "authenticated", true
                    ));
                }
            }
        }
        return Response.fail(ResponseCode.UNAUTHORIZED, "未登录");
    }

    /**
     * 静态方法：供 Filter 检查 cookie 是否合法
     */
    public static boolean isAuthenticated(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return false;
        for (Cookie cookie : cookies) {
            if (COOKIE_NAME.equals(cookie.getName()) && TOKEN_VALUE.equals(cookie.getValue())) {
                return true;
            }
        }
        return false;
    }

    public static String getCookieName() {
        return COOKIE_NAME;
    }
}
