package waliapi.xiaofuge.cn.cases.agent;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import waliapi.xiaofuge.cn.api.IAgentService;
import waliapi.xiaofuge.cn.api.dto.AgentChatRequestDTO;
import waliapi.xiaofuge.cn.api.dto.AgentChatResponseDTO;
import waliapi.xiaofuge.cn.api.dto.AgentConfigDTO;
import waliapi.xiaofuge.cn.domain.agent.adapter.repository.IAgentRepository;
import waliapi.xiaofuge.cn.domain.agent.model.entity.AgentConfigEntity;
import waliapi.xiaofuge.cn.domain.agent.service.IAgentArmoryService;
import waliapi.xiaofuge.cn.domain.agent.service.IAgentChatService;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
@Service
public class AgentServiceCase implements IAgentService {

    private final IAgentRepository agentRepository;
    private final IAgentArmoryService armoryService;
    private final IAgentChatService chatService;

    public AgentServiceCase(IAgentRepository agentRepository,
                            IAgentArmoryService armoryService,
                            IAgentChatService chatService) {
        this.agentRepository = agentRepository;
        this.armoryService = armoryService;
        this.chatService = chatService;
    }

    @Override
    public List<AgentConfigDTO> listAgents() {
        return agentRepository.getAllAgents().stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    public AgentConfigDTO getAgent(String id) {
        return toDTO(agentRepository.getAgentById(id));
    }

    @Override
    public AgentConfigDTO createAgent(AgentConfigDTO dto) {
        AgentConfigEntity entity = toEntity(dto);
        if (entity.getId() == null || entity.getId().isEmpty()) {
            entity.setId(UUID.randomUUID().toString());
        }
        AgentConfigEntity created = agentRepository.createAgent(entity);
        return toDTO(created);
    }

    @Override
    public boolean updateAgent(AgentConfigDTO dto) {
        return agentRepository.updateAgent(toEntity(dto));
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
    public AgentChatResponseDTO chat(AgentChatRequestDTO request) {
        String userId = request.getUserId();
        if (userId == null || userId.isEmpty()) {
            userId = "web";
        }
        String sessionId = request.getSessionId();
        if (sessionId == null || sessionId.isEmpty()) {
            sessionId = chatService.createSession(request.getAgentId(), userId);
        }
        String response = chatService.handleMessage(
                request.getAgentId(),
                sessionId,
                userId,
                request.getMessage()
        );
        return AgentChatResponseDTO.builder()
                .sessionId(sessionId)
                .response(response)
                .author(request.getAgentId())
                .build();
    }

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
