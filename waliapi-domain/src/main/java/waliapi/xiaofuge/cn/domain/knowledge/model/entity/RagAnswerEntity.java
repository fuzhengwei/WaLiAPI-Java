package waliapi.xiaofuge.cn.domain.knowledge.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

/**
 * RAG 回答实体
 * 封装 RAG 问答的完整返回结果
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RagAnswerEntity {

    /** 回答文本 */
    private String answer;

    /** 来源信息列表 */
    private List<SourceInfoEntity> sources;

    /** Token 使用信息 */
    private UsageInfoEntity usage;

    /** 检索详情列表 */
    private List<RetrievalDetailEntity> retrievalDetails;
}
