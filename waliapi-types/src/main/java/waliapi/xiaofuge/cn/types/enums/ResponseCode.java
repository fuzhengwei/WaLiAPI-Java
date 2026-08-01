package waliapi.xiaofuge.cn.types.enums;

import lombok.Getter;

/**
 * 统一响应码枚举。
 *
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Getter
public enum ResponseCode {

    SUCCESS("0000", "成功"),
    UN_ERROR("0001", "未知失败"),
    ILLEGAL_PARAMETER("0002", "非法参数"),
    NOT_FOUND("0003", "资源不存在"),
    CHANNEL_UNAVAILABLE("0004", "无可用渠道"),
    ADAPTOR_NOT_FOUND("0005", "无对应渠道适配器"),
    SECURITY_BLOCKED("0006", "请求被安全策略拦截"),
    QUOTA_EXCEEDED("0007", "配额已用尽"),
    UNAUTHORIZED("0008", "未授权访问"),
    REMOTE_ERROR("0009", "上游服务调用失败"),
    ;

    private final String code;
    private final String info;

    ResponseCode(String code, String info) {
        this.code = code;
        this.info = info;
    }
}
