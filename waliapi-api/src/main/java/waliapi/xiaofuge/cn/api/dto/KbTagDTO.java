package waliapi.xiaofuge.cn.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 知识库标签 DTO
 * 基于分块内容词频分析提取的高频词
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KbTagDTO {

    /** 词条 */
    private String word;

    /** 出现次数 */
    private Integer count;
}
