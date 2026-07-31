package waliapi.xiaofuge.cn.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KbAskRequestDTO {

    /** 问题内容 */
    private String question;

    /** 知识库ID */
    private String kbId;

    /** 返回Top-K条结果，默认5 */
    @Builder.Default
    private Integer topK = 5;

    /** 使用的模型名称 */
    private String model;

    /** 对话历史（可选） */
    private List<Map<String, String>> history;

    /** 是否启用深度研究模式 */
    @Builder.Default
    private Boolean deepResearch = false;

    /** 深度研究最大轮数 */
    @Builder.Default
    private Integer maxRounds = 3;

    /** 向量搜索权重（0-1） */
    @Builder.Default
    private Float vectorWeight = 0.7f;

    /** 关键词搜索权重（0-1） */
    @Builder.Default
    private Float keywordWeight = 0.3f;

    /** 搜索模式: hybrid/vector/keyword */
    @Builder.Default
    private String searchMode = "hybrid";
}
