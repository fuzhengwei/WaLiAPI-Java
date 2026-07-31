package waliapi.xiaofuge.cn.api;

import waliapi.xiaofuge.cn.api.dto.ChannelDTO;
import waliapi.xiaofuge.cn.api.dto.ApiKeyDTO;
import waliapi.xiaofuge.cn.api.dto.ApiKeyStatsDTO;
import waliapi.xiaofuge.cn.api.dto.ChannelStatsDTO;
import waliapi.xiaofuge.cn.api.dto.TestChannelResultDTO;
import java.util.List;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
public interface IChannelService {
    List<ChannelDTO> listChannels();
    ChannelDTO getChannel(String id);
    ChannelDTO createChannel(ChannelDTO channel);
    boolean updateChannel(ChannelDTO channel);
    boolean deleteChannel(String id);
    TestChannelResultDTO testChannel(String id);
    List<ApiKeyDTO> listApiKeys();
    ApiKeyDTO getApiKey(String id);
    ApiKeyDTO createApiKey(ApiKeyDTO apiKey);
    boolean updateApiKey(ApiKeyDTO apiKey);
    boolean deleteApiKey(String id);

    // ==================== Stats ====================

    /** 切换渠道启用/禁用状态 */
    boolean toggleChannelStatus(String id, Integer status);

    /** 渠道使用统计 */
    List<ChannelStatsDTO> getChannelStats();

    /** API Key 使用统计 */
    List<ApiKeyStatsDTO> getApiKeyStats();
}
