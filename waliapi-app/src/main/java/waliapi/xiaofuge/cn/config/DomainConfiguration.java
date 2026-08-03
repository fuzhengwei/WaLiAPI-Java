package waliapi.xiaofuge.cn.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import waliapi.xiaofuge.cn.domain.channel.adapter.port.IChannelAdaptor;
import waliapi.xiaofuge.cn.domain.channel.adapter.port.IChannelRepository;
import waliapi.xiaofuge.cn.domain.channel.service.IDispatcher;
import waliapi.xiaofuge.cn.domain.channel.service.dispatcher.Dispatcher;
import waliapi.xiaofuge.cn.domain.gateway.service.IGatewayService;
import waliapi.xiaofuge.cn.domain.gateway.service.proxy.ProxyService;
import waliapi.xiaofuge.cn.domain.log.adapter.port.ILogRepository;
import waliapi.xiaofuge.cn.domain.log.service.record.LogService;
import waliapi.xiaofuge.cn.domain.security.service.scanner.CredentialScanner;
import waliapi.xiaofuge.cn.domain.security.service.scanner.NetworkScanner;
import waliapi.xiaofuge.cn.domain.security.service.scanner.PathScanner;
import waliapi.xiaofuge.cn.domain.security.service.scanner.SecurityScanner;
import waliapi.xiaofuge.cn.domain.security.service.scanner.ToolRiskScanner;
import waliapi.xiaofuge.cn.domain.security.service.scanner.TrackingScanner;
import waliapi.xiaofuge.cn.domain.security.service.scanner.UnicodeScanner;

import java.util.List;

/**
 * 领域层 Bean 装配 - 2-2 安全审计引擎
 *
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Configuration
public class DomainConfiguration {

    @Bean
    public Dispatcher dispatcher(IChannelRepository channelRepository) {
        return new Dispatcher(channelRepository);
    }

    @Bean
    public ProxyService proxyService(IDispatcher dispatcher, List<IChannelAdaptor> adaptors) {
        return new ProxyService(dispatcher, adaptors);
    }

    @Bean
    public LogService logService(ILogRepository logRepository) {
        return new LogService(logRepository);
    }

    @Bean
    public CredentialScanner credentialScanner() { return new CredentialScanner(); }

    @Bean
    public NetworkScanner networkScanner() { return new NetworkScanner(); }

    @Bean
    public PathScanner pathScanner() { return new PathScanner(); }

    @Bean
    public ToolRiskScanner toolRiskScanner() { return new ToolRiskScanner(); }

    @Bean
    public TrackingScanner trackingScanner() { return new TrackingScanner(); }

    @Bean
    public UnicodeScanner unicodeScanner() { return new UnicodeScanner(); }

    @Bean
    public SecurityScanner securityScanner(CredentialScanner cs, PathScanner ps, UnicodeScanner us,
                                           NetworkScanner ns, ToolRiskScanner ts, TrackingScanner ts2) {
        return new SecurityScanner(cs, ps, us, ns, ts, ts2);
    }
}
