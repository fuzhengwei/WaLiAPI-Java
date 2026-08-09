package waliapi.xiaofuge.cn.infrastructure.adapter.repository;

import com.alibaba.fastjson.JSON;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import waliapi.xiaofuge.cn.domain.channel.adapter.repository.IChannelRepository;
import waliapi.xiaofuge.cn.domain.channel.model.entity.ApiKeyEntity;
import waliapi.xiaofuge.cn.domain.channel.model.entity.ApiKeyStatsEntity;
import waliapi.xiaofuge.cn.domain.channel.model.entity.ChannelEntity;
import waliapi.xiaofuge.cn.domain.channel.model.valobj.ChannelTypeVO;
import waliapi.xiaofuge.cn.domain.channel.model.entity.ChannelStatsEntity;
import waliapi.xiaofuge.cn.infrastructure.dao.IApiKeyDao;
import waliapi.xiaofuge.cn.infrastructure.dao.IChannelDao;
import waliapi.xiaofuge.cn.infrastructure.dao.po.ApiKeyPO;
import waliapi.xiaofuge.cn.infrastructure.dao.po.ChannelPO;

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
public class ChannelRepository implements IChannelRepository {

    private final IChannelDao channelDao;
    private final IApiKeyDao apiKeyDao;

    public ChannelRepository(IChannelDao channelDao, IApiKeyDao apiKeyDao) {
        this.channelDao = channelDao;
        this.apiKeyDao = apiKeyDao;
    }

    // ==================== Channel ====================

    @Override
    public List<ChannelEntity> getAllChannels() {
        return channelDao.getAllChannels().stream().map(this::toEntity).collect(Collectors.toList());
    }

    @Override
    public ChannelEntity getChannel(String id) {
        ChannelPO po = channelDao.getChannel(id);
        return po != null ? toEntity(po) : null;
    }

    @Override
    public List<ChannelEntity> getEnabledChannels() {
        return channelDao.getEnabledChannels().stream().map(this::toEntity).collect(Collectors.toList());
    }

    @Override
    public ChannelEntity createChannel(ChannelEntity channel) {
        ChannelPO po = toPO(channel);
        if (po.getId() == null || po.getId().isEmpty()) {
            po.setId(UUID.randomUUID().toString());
        }
        channelDao.insertChannel(po);
        channel.setId(po.getId());
        return channel;
    }

    @Override
    public boolean updateChannel(ChannelEntity channel) {
        ChannelPO po = toPO(channel);
        return channelDao.updateChannel(po) > 0;
    }

    @Override
    public boolean deleteChannel(String id) {
        return channelDao.deleteChannel(id) > 0;
    }

    @Override
    public boolean updateTestResult(String id, boolean ok) {
        String now = OffsetDateTime.now().toString();
        return channelDao.updateTestResult(id, now, ok ? 1 : 0) > 0;
    }

    // ==================== ApiKey ====================

    @Override
    public List<ApiKeyEntity> getAllApiKeys() {
        return apiKeyDao.getAllApiKeys().stream().map(this::toApiKeyEntity).collect(Collectors.toList());
    }

    @Override
    public ApiKeyEntity getApiKey(String id) {
        ApiKeyPO po = apiKeyDao.getApiKeyById(id);
        return po != null ? toApiKeyEntity(po) : null;
    }

    @Override
    public ApiKeyEntity getApiKeyByKey(String key) {
        ApiKeyPO po = apiKeyDao.getApiKeyByKey(key);
        return po != null ? toApiKeyEntity(po) : null;
    }

    @Override
    public ApiKeyEntity createApiKey(ApiKeyEntity apiKey) {
        ApiKeyPO po = toApiKeyPO(apiKey);
        if (po.getId() == null || po.getId().isEmpty()) {
            po.setId(UUID.randomUUID().toString());
        }
        apiKeyDao.insertApiKey(po);
        apiKey.setId(po.getId());
        return apiKey;
    }

    @Override
    public boolean updateApiKey(ApiKeyEntity apiKey) {
        ApiKeyPO po = toApiKeyPO(apiKey);
        return apiKeyDao.updateApiKey(po) > 0;
    }

    @Override
    public boolean deleteApiKey(String id) {
        return apiKeyDao.deleteApiKey(id) > 0;
    }

    @Override
    public boolean incrementQuotaUsed(String id, long delta) {
        return apiKeyDao.incrementQuotaUsed(id, delta) > 0;
    }

    // ==================== Stats ====================

    @Override
    public boolean toggleChannelStatus(String id, Integer status) {
        return channelDao.toggleStatus(id, status) > 0;
    }

    @Override
    public List<ChannelStatsEntity> getChannelStats() {
        List<Map<String, Object>> rows = channelDao.getChannelStats();
        if (rows == null) return List.of();
        return rows.stream().map(row -> ChannelStatsEntity.builder()
                .channelId((String) row.get("channelId"))
                .channelName((String) row.get("channelName"))
                .totalCalls(toLong(row.get("totalCalls")))
                .successCalls(toLong(row.get("successCalls")))
                .failedCalls(toLong(row.get("failedCalls")))
                .totalTokens(toLong(row.get("totalTokens")))
                .avgDurationMs(toDouble(row.get("avgDurationMs")))
                .build()
        ).collect(Collectors.toList());
    }

    @Override
    public List<ApiKeyStatsEntity> getApiKeyStats() {
        List<Map<String, Object>> rows = channelDao.getApiKeyStats();
        if (rows == null) return List.of();
        return rows.stream().map(row -> ApiKeyStatsEntity.builder()
                .apiKeyId((String) row.get("apiKeyId"))
                .apiKeyName((String) row.get("apiKeyName"))
                .totalCalls(toLong(row.get("totalCalls")))
                .successCalls(toLong(row.get("successCalls")))
                .failedCalls(toLong(row.get("failedCalls")))
                .totalTokens(toLong(row.get("totalTokens")))
                .avgDurationMs(toDouble(row.get("avgDurationMs")))
                .build()
        ).collect(Collectors.toList());
    }

    // ==================== Conversion ====================

    private ChannelEntity toEntity(ChannelPO po) {
        return ChannelEntity.builder()
                .id(po.getId())
                .name(po.getName())
                .type(ChannelTypeVO.fromValue(po.getType()))
                .baseUrl(po.getBaseUrl())
                .apiKey(po.getApiKey())
                .models(po.getModels() != null ? JSON.parseArray(po.getModels(), String.class) : null)
                .status(po.getStatus())
                .priority(po.getPriority())
                .weight(po.getWeight())
                .config(po.getConfig() != null ? JSON.parseObject(po.getConfig()) : null)
                .modelMapping(po.getModelMapping() != null ? JSON.parseObject(po.getModelMapping(), Map.class) : null)
                .lastTestAt(po.getLastTestAt())
                .lastTestOk(po.getLastTestOk())
                .createdAt(po.getCreatedAt())
                .updatedAt(po.getUpdatedAt())
                .build();
    }

    private ChannelPO toPO(ChannelEntity entity) {
        ChannelPO po = new ChannelPO();
        po.setId(entity.getId() != null ? entity.getId() : UUID.randomUUID().toString());
        po.setName(entity.getName());
        po.setType(entity.getType() != null ? entity.getType().getValue() : null);
        po.setBaseUrl(entity.getBaseUrl());
        po.setApiKey(entity.getApiKey());
        po.setModels(entity.getModels() != null ? JSON.toJSONString(entity.getModels()) : "[]");
        po.setStatus(entity.getStatus());
        po.setPriority(entity.getPriority());
        po.setWeight(entity.getWeight());
        po.setConfig(entity.getConfig() != null ? JSON.toJSONString(entity.getConfig()) : "{}");
        po.setModelMapping(entity.getModelMapping() != null ? JSON.toJSONString(entity.getModelMapping()) : "{}");
        po.setLastTestAt(entity.getLastTestAt());
        po.setLastTestOk(entity.getLastTestOk());
        po.setCreatedAt(entity.getCreatedAt() != null ? entity.getCreatedAt() : OffsetDateTime.now().toString());
        po.setUpdatedAt(OffsetDateTime.now().toString());
        return po;
    }

    private ApiKeyEntity toApiKeyEntity(ApiKeyPO po) {
        return ApiKeyEntity.builder()
                .id(po.getId())
                .name(po.getName())
                .key(po.getKey())
                .status(po.getStatus())
                .allowedModels(po.getAllowedModels() != null ? JSON.parseArray(po.getAllowedModels(), String.class) : null)
                .allowedChannels(po.getAllowedChannels() != null ? JSON.parseArray(po.getAllowedChannels(), String.class) : null)
                .quotaLimit(po.getQuotaLimit())
                .quotaUsed(po.getQuotaUsed())
                .expiresAt(po.getExpiresAt())
                .createdAt(po.getCreatedAt())
                .updatedAt(po.getUpdatedAt())
                .build();
    }

    private ApiKeyPO toApiKeyPO(ApiKeyEntity entity) {
        ApiKeyPO po = new ApiKeyPO();
        po.setId(entity.getId() != null ? entity.getId() : UUID.randomUUID().toString());
        po.setName(entity.getName());
        po.setKey(entity.getKey());
        po.setStatus(entity.getStatus());
        po.setAllowedModels(entity.getAllowedModels() != null ? JSON.toJSONString(entity.getAllowedModels()) : "[]");
        po.setAllowedChannels(entity.getAllowedChannels() != null ? JSON.toJSONString(entity.getAllowedChannels()) : "[]");
        po.setQuotaLimit(entity.getQuotaLimit());
        po.setQuotaUsed(entity.getQuotaUsed());
        po.setExpiresAt(entity.getExpiresAt());
        po.setCreatedAt(entity.getCreatedAt() != null ? entity.getCreatedAt() : OffsetDateTime.now().toString());
        po.setUpdatedAt(OffsetDateTime.now().toString());
        return po;
    }

    private long toLong(Object val) {
        if (val == null) return 0;
        if (val instanceof Number) return ((Number) val).longValue();
        return Long.parseLong(val.toString());
    }

    private double toDouble(Object val) {
        if (val == null) return 0;
        if (val instanceof Number) return ((Number) val).doubleValue();
        return Double.parseDouble(val.toString());
    }
}
