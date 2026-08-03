package waliapi.xiaofuge.cn.domain.gateway.model.entity;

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
public class ProxyRequestEntity {
    private String model;
    private Object body;          // raw JSON body (already in OpenAI format)
    private boolean stream;
    private String apiKey;        // caller's api key
    private String protocolType;  // "openai", "anthropic", "responses"
    private Map<String, String> headers;
}
