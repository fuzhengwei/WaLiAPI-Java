package waliapi.xiaofuge.cn.infrastructure.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import waliapi.xiaofuge.cn.infrastructure.dao.po.AgentConfigPO;

import java.util.List;
/**
 * @author xiaofuge bugstack.cn @小傅哥
 */

@Mapper
public interface IAgentDao {
    List<AgentConfigPO> getAllAgents();

    AgentConfigPO getAgentById(@Param("id") String id);

    AgentConfigPO getAgentByAgentId(@Param("agentId") String agentId);

    int insertAgent(AgentConfigPO agent);

    int updateAgent(AgentConfigPO agent);

    int deleteAgent(@Param("id") String id);
}
