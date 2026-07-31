package waliapi.xiaofuge.cn.domain.channel.model.entity;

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
public class ChannelEntity {
    private String id;
    private String name;
    private String type;          // openai, deepseek, claude, gemini, qwen, zhipu, moonshot, doubao, ollama, custom
    private String baseUrl;
    private String apiKey;
    private List<String> models;
    private Integer status;       // 1=enabled, 0=disabled
    private Integer priority;     // higher = first
    private Integer weight;       // within same priority group
    private Map<String, Object> config;
    private Map<String, String> modelMapping;
    private String lastTestAt;
    private Integer lastTestOk;
    private String createdAt;
    private String updatedAt;
}
