package waliapi.xiaofuge.cn.api;

import waliapi.xiaofuge.cn.api.dto.AgentChatRequestDTO;
import waliapi.xiaofuge.cn.api.dto.AgentChatResponseDTO;
import waliapi.xiaofuge.cn.api.dto.AgentConfigDTO;

import java.util.List;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
public interface IAgentService {
    List<AgentConfigDTO> listAgents();
    AgentConfigDTO getAgent(String id);
    AgentConfigDTO createAgent(AgentConfigDTO agent);
    boolean updateAgent(AgentConfigDTO agent);
    boolean deleteAgent(String id);
    String createSession(String agentId, String userId);
    AgentChatResponseDTO chat(AgentChatRequestDTO request);
}
