package waliapi.xiaofuge.cn.infrastructure.adapter.repository;

import com.alibaba.fastjson.JSON;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import waliapi.xiaofuge.cn.domain.agent.adapter.repository.IAgentRepository;
import waliapi.xiaofuge.cn.domain.agent.model.entity.AgentConfigEntity;
import waliapi.xiaofuge.cn.infrastructure.dao.IAgentDao;
import waliapi.xiaofuge.cn.infrastructure.dao.po.AgentConfigPO;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
/**
 * @author xiaofuge bugstack.cn @小傅哥
 */

@Slf4j
@Repository
public class AgentRepository implements IAgentRepository {

    private final IAgentDao agentDao;

    public AgentRepository(IAgentDao agentDao) {
        this.agentDao = agentDao;
    }

    @Override
    public List<AgentConfigEntity> getAllAgents() {
        return agentDao.getAllAgents().stream().map(this::toEntity).collect(Collectors.toList());
    }

    @Override
    public AgentConfigEntity getAgentById(String id) {
        AgentConfigPO po = agentDao.getAgentById(id);
        return po != null ? toEntity(po) : null;
    }

    @Override
    public AgentConfigEntity getAgentByAgentId(String agentId) {
        AgentConfigPO po = agentDao.getAgentByAgentId(agentId);
        return po != null ? toEntity(po) : null;
    }

    @Override
    public AgentConfigEntity createAgent(AgentConfigEntity agent) {
        AgentConfigPO po = toPO(agent);
        if (po.getId() == null || po.getId().isEmpty()) {
            po.setId(UUID.randomUUID().toString());
        }
        agentDao.insertAgent(po);
        agent.setId(po.getId());
        return agent;
    }

    @Override
    public boolean updateAgent(AgentConfigEntity agent) {
        AgentConfigPO po = toPO(agent);
        return agentDao.updateAgent(po) > 0;
    }

    @Override
    public boolean deleteAgent(String id) {
        return agentDao.deleteAgent(id) > 0;
    }

    // ==================== Conversion ====================

    private AgentConfigEntity toEntity(AgentConfigPO po) {
        return AgentConfigEntity.builder()
                .id(po.getId())
                .agentId(po.getAgentId())
                .name(po.getName())
                .agentName(po.getAgentName())
                .agentDesc(po.getAgentDesc())
                .appName(po.getAppName())
                .systemPrompt(po.getSystemPrompt())
                .description(po.getDescription())
                .model(po.getModel())
                .configJson(po.getConfigJson())
                .tools(po.getTools() != null ? JSON.parseArray(po.getTools(), String.class) : null)
                .metadata(po.getMetadata() != null ? JSON.parseObject(po.getMetadata(), Map.class) : null)
                .enabled(po.getEnabled())
                .createdAt(po.getCreatedAt())
                .updatedAt(po.getUpdatedAt())
                .build();
    }

    private AgentConfigPO toPO(AgentConfigEntity entity) {
        AgentConfigPO po = new AgentConfigPO();
        po.setId(entity.getId() != null ? entity.getId() : UUID.randomUUID().toString());
        po.setAgentId(entity.getAgentId());
        po.setName(entity.getName());
        po.setAgentName(entity.getAgentName());
        po.setAgentDesc(entity.getAgentDesc());
        po.setAppName(entity.getAppName());
        po.setSystemPrompt(entity.getSystemPrompt());
        po.setDescription(entity.getDescription());
        po.setModel(entity.getModel());
        po.setConfigJson(entity.getConfigJson());
        po.setTools(entity.getTools() != null ? JSON.toJSONString(entity.getTools()) : "[]");
        po.setMetadata(entity.getMetadata() != null ? JSON.toJSONString(entity.getMetadata()) : "{}");
        po.setEnabled(entity.getEnabled());
        po.setCreatedAt(entity.getCreatedAt() != null ? entity.getCreatedAt() : OffsetDateTime.now().toString());
        po.setUpdatedAt(OffsetDateTime.now().toString());
        return po;
    }
}
