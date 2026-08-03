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
public class KbAskResponseDTO {

    /** 回答文本 */
    private String answer;

    /** 来源信息列表 */
    private List<Map<String, Object>> sources;

    /** Token 使用信息 */
    private Map<String, Object> usage;

    /** 检索详情列表 */
    private List<Map<String, Object>> retrievalDetails;
}
