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
public class SourceInfoEntity {

    /** 文件名 */
    private String filename;

    /** 相似度分数 */
    private Float score;

    /** 内容片段 */
    private String snippet;
}
