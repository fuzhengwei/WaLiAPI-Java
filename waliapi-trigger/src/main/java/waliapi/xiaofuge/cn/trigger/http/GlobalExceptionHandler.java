package waliapi.xiaofuge.cn.trigger.http;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import waliapi.xiaofuge.cn.api.response.Response;
import waliapi.xiaofuge.cn.types.enums.ResponseCode;
import waliapi.xiaofuge.cn.types.exception.AppException;

/**
 * 全局异常处理。
 * <p>
 * 将应用异常与未知异常统一转换为标准 {@link Response}，避免在各 Controller 中重复拼装错误响应。
 *
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(AppException.class)
    public Response<Void> handleAppException(AppException e) {
        log.warn("应用异常: code={}, msg={}", e.getCode(), e.getInfo());
        return Response.<Void>builder()
                .code(e.getCode())
                .info(e.getInfo() != null ? e.getInfo() : e.getMessage())
                .build();
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public Response<Void> handleIllegalArgument(IllegalArgumentException e) {
        log.warn("参数异常: {}", e.getMessage());
        return Response.fail(ResponseCode.ILLEGAL_PARAMETER, e.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public Response<Void> handleException(Exception e) {
        log.error("未捕获异常", e);
        return Response.fail(ResponseCode.UN_ERROR, e.getMessage());
    }
}
