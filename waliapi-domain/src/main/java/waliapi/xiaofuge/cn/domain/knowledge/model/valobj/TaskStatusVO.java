package waliapi.xiaofuge.cn.domain.knowledge.model.valobj;

import lombok.Getter;

/**
 * 任务状态枚举
 * 表示异步任务的执行状态
 */
@Getter
public enum TaskStatusVO {

    /** 待执行 */
    PENDING("pending", "待执行"),

    /** 执行中 */
    RUNNING("running", "执行中"),

    /** 已完成 */
    COMPLETED("completed", "已完成"),

    /** 已失败 */
    FAILED("failed", "已失败");

    private final String code;
    private final String info;

    TaskStatusVO(String code, String info) {
        this.code = code;
        this.info = info;
    }
}
