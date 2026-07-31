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
public class ChannelDTO {
    private String id;
    private String name;
    private String type;
    private String baseUrl;
    private String apiKey;
    private List<String> models;
    private Integer status;
    private Integer priority;
    private Integer weight;
    private Map<String, Object> config;
    private Map<String, String> modelMapping;
    private String lastTestAt;
    private Integer lastTestOk;
    private String createdAt;
    private String updatedAt;
}
