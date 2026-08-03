package waliapi.xiaofuge.cn.domain.agent.service;

import waliapi.xiaofuge.cn.domain.agent.model.entity.AgentConfigEntity;
import waliapi.xiaofuge.cn.domain.agent.model.entity.AgentRegisterEntity;

import java.util.List;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
public interface IAgentArmoryService {
    AgentRegisterEntity assemble(String agentId);
    AgentRegisterEntity assemble(AgentConfigEntity config);
    AgentRegisterEntity getRegistered(String agentId);
    void unregister(String agentId);
    List<AgentRegisterEntity> listRegistered();
}
