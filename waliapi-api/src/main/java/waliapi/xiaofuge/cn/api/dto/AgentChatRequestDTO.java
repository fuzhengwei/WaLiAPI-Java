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
public class AgentChatRequestDTO {
    private String agentId;
    private String sessionId;
    private String userId;
    private String message;
}
