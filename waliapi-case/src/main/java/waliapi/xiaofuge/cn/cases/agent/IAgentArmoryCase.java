package waliapi.xiaofuge.cn.cases.agent;

import waliapi.xiaofuge.cn.api.dto.AgentConfigDTO;
import java.util.List;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
public interface IAgentArmoryCase {
    List<AgentConfigDTO> queryAgentList();
    AgentConfigDTO queryAgent(String id);
    AgentConfigDTO createAgent(AgentConfigDTO agent);
    boolean updateAgent(AgentConfigDTO agent);
    boolean deleteAgent(String id);
    String createSession(String agentId, String userId);
    Object chat(String agentId, String sessionId, String userId, String message);
}
