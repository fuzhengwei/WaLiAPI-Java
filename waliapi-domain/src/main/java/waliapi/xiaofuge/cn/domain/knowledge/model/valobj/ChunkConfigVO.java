package waliapi.xiaofuge.cn.domain.knowledge.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 分块配置值对象
 * 定义文本分块的大小和重叠参数
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChunkConfigVO {

    /** 分块大小（字符数），默认 512 */
    @Builder.Default
    private Integer chunkSize = 512;

    /** 分块重叠（字符数），默认 64 */
    @Builder.Default
    private Integer chunkOverlap = 64;
}
