package waliapi.xiaofuge.cn.domain.channel.adapter.repository;

import waliapi.xiaofuge.cn.domain.channel.model.entity.ApiKeyEntity;
import waliapi.xiaofuge.cn.domain.channel.model.entity.ApiKeyStatsEntity;
import waliapi.xiaofuge.cn.domain.channel.model.entity.ChannelEntity;
import waliapi.xiaofuge.cn.domain.channel.model.entity.ChannelStatsEntity;
import java.util.List;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
public interface IChannelRepository {
    List<ChannelEntity> getAllChannels();
    ChannelEntity getChannel(String id);
    List<ChannelEntity> getEnabledChannels();
    ChannelEntity createChannel(ChannelEntity channel);
    boolean updateChannel(ChannelEntity channel);
    boolean deleteChannel(String id);
    boolean updateTestResult(String id, boolean ok);
    // ApiKey
    List<ApiKeyEntity> getAllApiKeys();
    ApiKeyEntity getApiKey(String id);
    ApiKeyEntity getApiKeyByKey(String key);
    ApiKeyEntity createApiKey(ApiKeyEntity apiKey);
    boolean updateApiKey(ApiKeyEntity apiKey);
    boolean deleteApiKey(String id);
    boolean incrementQuotaUsed(String id, long delta);

    // ==================== Stats ====================

    /** 切换渠道启用/禁用状态 */
    boolean toggleChannelStatus(String id, Integer status);

    /** 渠道使用统计 */
    List<ChannelStatsEntity> getChannelStats();

    /** API Key 使用统计 */
    List<ApiKeyStatsEntity> getApiKeyStats();
}
