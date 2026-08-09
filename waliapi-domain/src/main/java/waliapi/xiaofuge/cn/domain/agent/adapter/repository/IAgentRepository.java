package waliapi.xiaofuge.cn.domain.agent.adapter.repository;

import waliapi.xiaofuge.cn.domain.agent.model.entity.AgentConfigEntity;

import java.util.List;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
public interface IAgentRepository {
    List<AgentConfigEntity> getAllAgents();

    AgentConfigEntity getAgentById(String id);

    AgentConfigEntity getAgentByAgentId(String agentId);

    AgentConfigEntity createAgent(AgentConfigEntity agent);

    boolean updateAgent(AgentConfigEntity agent);

    boolean deleteAgent(String id);
}
