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
public class ChatRequestDTO {
    private String model;
    private List<Map<String, Object>> messages;
    private Boolean stream;
    private Double temperature;
    private Double topP;
    private Integer maxTokens;
    private List<Map<String, Object>> tools;
    private String toolChoice;
    private Object input;
    private String system;
    private List<String> stop;
    private Map<String, Object> extra;
}
