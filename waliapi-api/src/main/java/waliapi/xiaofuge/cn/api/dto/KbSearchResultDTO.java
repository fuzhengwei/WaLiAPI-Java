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
public class KbSearchResultDTO {
    private String chunkId;
    private String docId;
    private String filename;
    private String content;
    private Float score;
    private Float vectorScore;
    private Float keywordScore;
    private Map<String, Object> metadata;
}
