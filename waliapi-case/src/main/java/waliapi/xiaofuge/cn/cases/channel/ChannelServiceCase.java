package waliapi.xiaofuge.cn.cases.channel;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import waliapi.xiaofuge.cn.api.dto.*;
import waliapi.xiaofuge.cn.domain.channel.adapter.repository.IChannelRepository;
import waliapi.xiaofuge.cn.domain.channel.model.entity.ApiKeyEntity;
import waliapi.xiaofuge.cn.domain.channel.model.entity.ChannelEntity;
import waliapi.xiaofuge.cn.domain.channel.model.valobj.ChannelTypeVO;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
@Service
public class ChannelServiceCase implements IChannelServiceCase {

    private final IChannelRepository channelRepository;

    public ChannelServiceCase(IChannelRepository channelRepository) {
        this.channelRepository = channelRepository;
    }

    @Override
    public List<ChannelDTO> listChannels() {
        return channelRepository.getAllChannels().stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    public ChannelDTO getChannel(String id) {
        return toDTO(channelRepository.getChannel(id));
    }

    @Override
    public ChannelDTO createChannel(ChannelDTO dto) {
        ChannelEntity entity = toEntity(dto);
        if (entity.getId() == null || entity.getId().isEmpty()) {
            entity.setId(UUID.randomUUID().toString());
        }
        ChannelEntity created = channelRepository.createChannel(entity);
        return toDTO(created);
    }

    @Override
    public boolean updateChannel(ChannelDTO dto) {
        return channelRepository.updateChannel(toEntity(dto));
    }

    @Override
    public boolean deleteChannel(String id) {
        return channelRepository.deleteChannel(id);
    }

    @Override
    public TestChannelResultDTO testChannel(String id) {
        // TODO: 实际调用 adaptor.test()
        return TestChannelResultDTO.builder()
                .channelId(id)
                .success(true)
                .message("Test not yet implemented")
                .durationMs(0)
                .build();
    }

    @Override
    public List<ApiKeyDTO> listApiKeys() {
        return channelRepository.getAllApiKeys().stream()
                .map(this::toApiKeyDTO)
                .collect(Collectors.toList());
    }

    @Override
    public ApiKeyDTO getApiKey(String id) {
        return toApiKeyDTO(channelRepository.getApiKey(id));
    }

    @Override
    public ApiKeyDTO createApiKey(ApiKeyDTO dto) {
        ApiKeyEntity entity = toApiKeyEntity(dto);
        if (entity.getId() == null || entity.getId().isEmpty()) {
            entity.setId(UUID.randomUUID().toString());
        }
        if (entity.getKey() == null || entity.getKey().isEmpty()) {
            entity.setId("sk-waliapi-" + UUID.randomUUID().toString().replace("-", ""));
        }
        ApiKeyEntity created = channelRepository.createApiKey(entity);
        return toApiKeyDTO(created);
    }

    @Override
    public boolean updateApiKey(ApiKeyDTO dto) {
        return channelRepository.updateApiKey(toApiKeyEntity(dto));
    }

    @Override
    public boolean deleteApiKey(String id) {
        return channelRepository.deleteApiKey(id);
    }

    // ==================== Stats ====================

    @Override
    public boolean toggleChannelStatus(String id, Integer status) {
        return channelRepository.toggleChannelStatus(id, status);
    }

    @Override
    public List<ChannelStatsDTO> getChannelStats() {
        return channelRepository.getChannelStats().stream()
                .map(e -> ChannelStatsDTO.builder()
                        .channelId(e.getChannelId())
                        .channelName(e.getChannelName())
                        .totalCalls(e.getTotalCalls())
                        .successCalls(e.getSuccessCalls())
                        .failedCalls(e.getFailedCalls())
                        .totalTokens(e.getTotalTokens())
                        .avgDurationMs(e.getAvgDurationMs())
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    public List<ApiKeyStatsDTO> getApiKeyStats() {
        return channelRepository.getApiKeyStats().stream()
                .map(e -> ApiKeyStatsDTO.builder()
                        .apiKeyId(e.getApiKeyId())
                        .apiKeyName(e.getApiKeyName())
                        .totalCalls(e.getTotalCalls())
                        .successCalls(e.getSuccessCalls())
                        .failedCalls(e.getFailedCalls())
                        .totalTokens(e.getTotalTokens())
                        .avgDurationMs(e.getAvgDurationMs())
                        .build())
                .collect(Collectors.toList());
    }

    private ChannelDTO toDTO(ChannelEntity entity) {
        if (entity == null) return null;
        return ChannelDTO.builder()
                .id(entity.getId())
                .name(entity.getName())
                .type(entity.getType() != null ? entity.getType().getValue() : null)
                .baseUrl(entity.getBaseUrl())
                .apiKey(entity.getApiKey())
                .models(entity.getModels())
                .status(entity.getStatus())
                .priority(entity.getPriority())
                .weight(entity.getWeight())
                .config(entity.getConfig())
                .modelMapping(entity.getModelMapping())
                .lastTestAt(entity.getLastTestAt())
                .lastTestOk(entity.getLastTestOk())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    private ChannelEntity toEntity(ChannelDTO dto) {
        if (dto == null) return null;
        return ChannelEntity.builder()
                .id(dto.getId())
                .name(dto.getName())
                .type(ChannelTypeVO.fromValue(dto.getType()))
                .baseUrl(dto.getBaseUrl())
                .apiKey(dto.getApiKey())
                .models(dto.getModels())
                .status(dto.getStatus())
                .priority(dto.getPriority())
                .weight(dto.getWeight())
                .config(dto.getConfig())
                .modelMapping(dto.getModelMapping())
                .lastTestAt(dto.getLastTestAt())
                .lastTestOk(dto.getLastTestOk())
                .createdAt(dto.getCreatedAt())
                .updatedAt(dto.getUpdatedAt())
                .build();
    }

    private ApiKeyDTO toApiKeyDTO(ApiKeyEntity entity) {
        if (entity == null) return null;
        return ApiKeyDTO.builder()
                .id(entity.getId())
                .name(entity.getName())
                .key(entity.getKey())
                .status(entity.getStatus())
                .allowedModels(entity.getAllowedModels())
                .allowedChannels(entity.getAllowedChannels())
                .quotaLimit(entity.getQuotaLimit())
                .quotaUsed(entity.getQuotaUsed())
                .expiresAt(entity.getExpiresAt())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    private ApiKeyEntity toApiKeyEntity(ApiKeyDTO dto) {
        if (dto == null) return null;
        return ApiKeyEntity.builder()
                .id(dto.getId())
                .name(dto.getName())
                .key(dto.getKey())
                .status(dto.getStatus())
                .allowedModels(dto.getAllowedModels())
                .allowedChannels(dto.getAllowedChannels())
                .quotaLimit(dto.getQuotaLimit())
                .quotaUsed(dto.getQuotaUsed())
                .expiresAt(dto.getExpiresAt())
                .createdAt(dto.getCreatedAt())
                .updatedAt(dto.getUpdatedAt())
                .build();
    }
}
