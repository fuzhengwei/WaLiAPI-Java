package waliapi.xiaofuge.cn.api;

import waliapi.xiaofuge.cn.api.dto.ChannelDTO;
import waliapi.xiaofuge.cn.api.dto.ApiKeyDTO;
import waliapi.xiaofuge.cn.api.dto.TestChannelResultDTO;
import java.util.List;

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
}
