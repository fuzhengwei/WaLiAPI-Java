package waliapi.xiaofuge.cn.domain.knowledge.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Token 使用信息实体
 * 记录 RAG 问答中的 Token 消耗
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UsageInfoEntity {

    /** 提示 Token 数 */
    private Long promptTokens;

    /** 补全 Token 数 */
    private Long completionTokens;

    /** 总 Token 数 */
    private Long totalTokens;
}
