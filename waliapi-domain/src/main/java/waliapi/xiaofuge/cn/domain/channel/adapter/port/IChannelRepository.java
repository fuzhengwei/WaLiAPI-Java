package waliapi.xiaofuge.cn.domain.channel.adapter.port;

import waliapi.xiaofuge.cn.domain.channel.model.entity.ApiKeyEntity;
import waliapi.xiaofuge.cn.domain.channel.model.entity.ChannelEntity;
import java.util.List;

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
}
