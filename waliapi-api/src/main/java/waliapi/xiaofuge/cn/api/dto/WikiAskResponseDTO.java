package waliapi.xiaofuge.cn.api.dto;

import lombok.Builder;
import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
@Builder
public class WikiAskResponseDTO {
    private String answer;
    private List<Map<String, Object>> sources;
    private Map<String, Object> usage;
}
