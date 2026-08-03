package waliapi.xiaofuge.cn.api.dto;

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
public class CreateKbDTO {

    /** 知识库名称 */
    private String name;

    /** 知识库描述 */
    private String description;

    /** 嵌入模型名称 */
    private String embeddingModel;

    /** 嵌入渠道ID */
    private String embeddingChannelId;

    /** 分块大小（可选，默认512） */
    private Integer chunkSize;

    /** 分块重叠（可选，默认50） */
    private Integer chunkOverlap;

    /** 标签（JSON数组字符串） */
    private String tags;
}
