package waliapi.xiaofuge.cn.infrastructure.dao.po;

import lombok.Data;

/**
 * 知识库对话历史PO
 * 对应 kb_conversations 表
 */
@Data
public class KbConversationPO {

    /** 主键ID */
    private String id;

    /** 所属知识库ID */
    private String kbId;

    /** 角色: user/assistant */
    private String role;

    /** 内容 */
    private String content;

    /** 来源信息（JSON字符串） */
    private String sources;

    /** 使用的模型 */
    private String model;

    /** 消耗Token数 */
    private Integer tokensUsed;

    /** 创建时间 */
    private String createdAt;
}
