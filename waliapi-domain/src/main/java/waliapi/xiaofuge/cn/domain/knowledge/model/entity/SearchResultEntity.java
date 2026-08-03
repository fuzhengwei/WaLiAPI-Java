package waliapi.xiaofuge.cn.domain.knowledge.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.Map;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearchResultEntity {

    /** 分块ID */
    private String chunkId;

    /** 文档ID */
    private String docId;

    /** 文件名 */
    private String filename;

    /** 分块内容 */
    private String content;

    /** 相似度分数 */
    private Float score;

    /** 元数据 */
    private Map<String, Object> metadata;
}
