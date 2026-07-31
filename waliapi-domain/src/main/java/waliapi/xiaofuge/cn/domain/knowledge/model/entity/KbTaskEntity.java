package waliapi.xiaofuge.cn.domain.knowledge.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KbTaskEntity {

    /** 主键ID */
    private String id;

    /** 所属知识库ID */
    private String kbId;

    /** 关联文档ID */
    private String docId;

    /** 任务类型: index/embed/rebuild */
    private String taskType;

    /** 任务状态: pending/running/completed/failed */
    private String status;

    /** 进度百分比 (0-100) */
    private Integer progress;

    /** 总条目数 */
    private Integer totalItems;

    /** 已完成条目数 */
    private Integer doneItems;

    /** 错误信息 */
    private String errorMessage;

    /** 创建时间 */
    private String createdAt;

    /** 完成时间 */
    private String completedAt;
}
