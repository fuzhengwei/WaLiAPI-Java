package waliapi.xiaofuge.cn.cases.agent;

import lombok.extern.slf4j.Slf4j;
import waliapi.xiaofuge.cn.api.dto.AgentChatRequestDTO;
import waliapi.xiaofuge.cn.api.dto.AgentChatResponseDTO;
import waliapi.xiaofuge.cn.api.dto.AgentConfigDTO;
import waliapi.xiaofuge.cn.domain.agent.adapter.port.IAgentRepository;
import waliapi.xiaofuge.cn.domain.agent.model.entity.AgentConfigEntity;
import waliapi.xiaofuge.cn.domain.agent.service.IAgentArmoryService;
import waliapi.xiaofuge.cn.domain.agent.service.IAgentChatService;
import waliapi.xiaofuge.cn.types.exception.AppException;
import waliapi.xiaofuge.cn.types.enums.ResponseCode;

import java.util.List;
import java.util.stream.Collectors;
/**
 * @author xiaofuge bugstack.cn @小傅哥
 */

@Slf4j
public class AgentArmoryCaseService implements IAgentArmoryCase {

    private final IAgentRepository agentRepository;
    private final IAgentArmoryService armoryService;
    private final IAgentChatService chatService;

    public AgentArmoryCaseService(IAgentRepository agentRepository,
                                   IAgentArmoryService armoryService,
                                   IAgentChatService chatService) {
        this.agentRepository = agentRepository;
        this.armoryService = armoryService;
        this.chatService = chatService;
    }

    @Override
    public List<AgentConfigDTO> queryAgentList() {
        List<AgentConfigEntity> entities = agentRepository.getAllAgents();
        return entities.stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    public AgentConfigDTO queryAgent(String id) {
        AgentConfigEntity entity = agentRepository.getAgentById(id);
        if (entity == null) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "Agent not found: " + id);
        }
        return toDTO(entity);
    }

    @Override
    public AgentConfigDTO createAgent(AgentConfigDTO agent) {
        AgentConfigEntity entity = toEntity(agent);
        AgentConfigEntity created = agentRepository.createAgent(entity);
        return toDTO(created);
    }

    @Override
    public boolean updateAgent(AgentConfigDTO agent) {
        AgentConfigEntity entity = toEntity(agent);
        return agentRepository.updateAgent(entity);
    }

    @Override
    public boolean deleteAgent(String id) {
        return agentRepository.deleteAgent(id);
    }

    @Override
    public String createSession(String agentId, String userId) {
        return chatService.createSession(agentId, userId);
    }

    @Override
    public Object chat(String agentId, String sessionId, String userId, String message) {
        String response = chatService.handleMessage(agentId, sessionId, userId, message);
        return AgentChatResponseDTO.builder()
                .sessionId(sessionId)
                .response(response)
                .author(agentId)
                .build();
    }

    // ---- Mapping helpers ----

    private AgentConfigDTO toDTO(AgentConfigEntity entity) {
        if (entity == null) return null;
        return AgentConfigDTO.builder()
                .id(entity.getId())
                .agentId(entity.getAgentId())
                .agentName(entity.getAgentName())
                .agentDesc(entity.getAgentDesc())
                .appName(entity.getAppName())
                .configJson(entity.getConfigJson())
                .status(entity.getStatus())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    private AgentConfigEntity toEntity(AgentConfigDTO dto) {
        if (dto == null) return null;
        return AgentConfigEntity.builder()
                .id(dto.getId())
                .agentId(dto.getAgentId())
                .agentName(dto.getAgentName())
                .agentDesc(dto.getAgentDesc())
                .appName(dto.getAppName())
                .configJson(dto.getConfigJson())
                .status(dto.getStatus())
                .createdAt(dto.getCreatedAt())
                .updatedAt(dto.getUpdatedAt())
                .build();
    }
}
