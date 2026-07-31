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
public class KbSearchRequestDTO {
    private String query;
    private Integer topK;
    private Float vectorWeight;
    private Float keywordWeight;
    private String searchMode;
}
