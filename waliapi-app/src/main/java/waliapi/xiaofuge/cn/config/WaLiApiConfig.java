package waliapi.xiaofuge.cn.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import waliapi.xiaofuge.cn.domain.agent.adapter.port.IAgentRepository;
import waliapi.xiaofuge.cn.domain.agent.service.AgentArmoryService;
import waliapi.xiaofuge.cn.domain.agent.service.AgentChatService;
import waliapi.xiaofuge.cn.domain.channel.adapter.port.IChannelRepository;
import waliapi.xiaofuge.cn.domain.channel.service.Dispatcher;
import waliapi.xiaofuge.cn.domain.gateway.service.ProxyService;
import waliapi.xiaofuge.cn.domain.channel.adapter.port.IChannelAdaptor;

import java.util.List;

@Configuration
public class WaLiApiConfig {

    @Bean
    public Dispatcher dispatcher(IChannelRepository channelRepository) {
        return new Dispatcher(channelRepository);
    }

    @Bean
    public ProxyService proxyService(Dispatcher dispatcher, List<IChannelAdaptor> adaptors) {
        return new ProxyService(dispatcher, adaptors);
    }

    @Bean
    public AgentArmoryService agentArmoryService(IAgentRepository agentRepository) {
        return new AgentArmoryService(agentRepository);
    }

    @Bean
    public AgentChatService agentChatService(AgentArmoryService armoryService,
                                             IAgentRepository agentRepository,
                                             IChannelRepository channelRepository) {
        return new AgentChatService(armoryService, agentRepository, channelRepository);
    }
}
