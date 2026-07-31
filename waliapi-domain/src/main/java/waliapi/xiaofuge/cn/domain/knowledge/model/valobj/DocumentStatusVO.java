package waliapi.xiaofuge.cn.domain.knowledge.model.valobj;

import lombok.Getter;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Getter
public enum DocumentStatusVO {

    /** 待处理 */
    PENDING("pending", "待处理"),

    /** 处理中 */
    PROCESSING("processing", "处理中"),

    /** 就绪 */
    READY("ready", "就绪"),

    /** 错误 */
    ERROR("error", "错误");

    private final String code;
    private final String info;

    DocumentStatusVO(String code, String info) {
        this.code = code;
        this.info = info;
    }
}
