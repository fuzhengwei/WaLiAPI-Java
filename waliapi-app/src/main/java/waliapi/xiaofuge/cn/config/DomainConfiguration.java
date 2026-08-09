package waliapi.xiaofuge.cn.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.util.List;

import waliapi.xiaofuge.cn.domain.agent.adapter.port.IAgentRepository;
import waliapi.xiaofuge.cn.domain.agent.service.IAgentArmoryService;
import waliapi.xiaofuge.cn.domain.agent.service.armory.AgentArmoryService;
import waliapi.xiaofuge.cn.domain.agent.service.armory.factory.IAgentBuilder;
import waliapi.xiaofuge.cn.domain.agent.service.armory.factory.LlmAgentBuilder;
import waliapi.xiaofuge.cn.domain.agent.service.armory.factory.LoopAgentBuilder;
import waliapi.xiaofuge.cn.domain.agent.service.armory.factory.ParallelAgentBuilder;
import waliapi.xiaofuge.cn.domain.agent.service.armory.factory.SequentialAgentBuilder;
import waliapi.xiaofuge.cn.domain.agent.service.chat.AgentChatService;
import waliapi.xiaofuge.cn.domain.channel.adapter.port.IChannelAdaptor;
import waliapi.xiaofuge.cn.domain.channel.adapter.port.IChannelRepository;
import waliapi.xiaofuge.cn.domain.channel.service.IDispatcher;
import waliapi.xiaofuge.cn.domain.channel.service.dispatcher.Dispatcher;
import waliapi.xiaofuge.cn.domain.gateway.service.IGatewayService;
import waliapi.xiaofuge.cn.domain.gateway.service.proxy.ProxyService;
import waliapi.xiaofuge.cn.domain.knowledge.adapter.port.IEmbedder;
import waliapi.xiaofuge.cn.domain.knowledge.adapter.port.IKbRepository;
import waliapi.xiaofuge.cn.domain.knowledge.service.IEmbedderService;
import waliapi.xiaofuge.cn.domain.knowledge.service.IRetrieverService;
import waliapi.xiaofuge.cn.domain.knowledge.service.IIndexService;
import waliapi.xiaofuge.cn.domain.knowledge.service.ITextSplitter;
import waliapi.xiaofuge.cn.domain.knowledge.service.chunk.TextSplitter;
import waliapi.xiaofuge.cn.domain.knowledge.service.embed.EmbedderService;
import waliapi.xiaofuge.cn.domain.knowledge.service.importer.ImporterService;
import waliapi.xiaofuge.cn.domain.knowledge.service.importer.strategy.GitImportStrategy;
import waliapi.xiaofuge.cn.domain.knowledge.service.importer.strategy.ImportStrategy;
import waliapi.xiaofuge.cn.domain.knowledge.service.importer.strategy.LocalDirImportStrategy;
import waliapi.xiaofuge.cn.domain.knowledge.service.importer.strategy.UrlImportStrategy;
import waliapi.xiaofuge.cn.domain.knowledge.service.index.IndexService;
import waliapi.xiaofuge.cn.domain.knowledge.service.parser.CodeParser;
import waliapi.xiaofuge.cn.domain.knowledge.service.parser.DocumentParser;
import waliapi.xiaofuge.cn.domain.knowledge.service.rag.RagContextBuilder;
import waliapi.xiaofuge.cn.domain.knowledge.service.rag.RagService;
import waliapi.xiaofuge.cn.domain.knowledge.service.retrieve.RetrieverService;
import waliapi.xiaofuge.cn.domain.knowledge.service.retrieve.strategy.HybridSearchStrategy;
import waliapi.xiaofuge.cn.domain.knowledge.service.retrieve.strategy.KeywordSearchStrategy;
import waliapi.xiaofuge.cn.domain.knowledge.service.retrieve.strategy.SearchStrategy;
import waliapi.xiaofuge.cn.domain.knowledge.service.retrieve.strategy.SearchStrategyFactory;
import waliapi.xiaofuge.cn.domain.knowledge.service.retrieve.strategy.VectorSearchStrategy;
import waliapi.xiaofuge.cn.domain.log.adapter.port.ILogRepository;
import waliapi.xiaofuge.cn.domain.log.service.record.LogService;
import waliapi.xiaofuge.cn.domain.protocol.service.protocol.AnthropicConverter;
import waliapi.xiaofuge.cn.domain.protocol.service.protocol.ProtocolDetector;
import waliapi.xiaofuge.cn.domain.protocol.service.protocol.ResponsesConverter;
import waliapi.xiaofuge.cn.domain.security.service.scanner.CredentialScanner;
import waliapi.xiaofuge.cn.domain.security.service.scanner.NetworkScanner;
import waliapi.xiaofuge.cn.domain.security.service.scanner.PathScanner;
import waliapi.xiaofuge.cn.domain.security.service.scanner.SecurityScanner;
import waliapi.xiaofuge.cn.domain.security.service.scanner.ToolRiskScanner;
import waliapi.xiaofuge.cn.domain.security.service.scanner.TrackingScanner;
import waliapi.xiaofuge.cn.domain.security.service.scanner.UnicodeScanner;
import waliapi.xiaofuge.cn.domain.stats.adapter.port.IStatsRepository;
import waliapi.xiaofuge.cn.domain.stats.service.metrics.StatsService;
import waliapi.xiaofuge.cn.domain.wiki.adapter.port.IWikiLlmService;
import waliapi.xiaofuge.cn.domain.wiki.adapter.port.IWikiRepository;
import waliapi.xiaofuge.cn.domain.wiki.service.IWikiGraphService;
import waliapi.xiaofuge.cn.domain.wiki.service.IWikiIngestService;
import waliapi.xiaofuge.cn.domain.wiki.service.IWikiRagService;
import waliapi.xiaofuge.cn.domain.wiki.service.IWikiSearchService;
import waliapi.xiaofuge.cn.domain.wiki.service.graph.WikiGraphService;
import waliapi.xiaofuge.cn.domain.wiki.service.ingest.WikiIngestService;
import waliapi.xiaofuge.cn.domain.wiki.service.rag.WikiRagService;
import waliapi.xiaofuge.cn.domain.wiki.service.search.WikiSearchService;

/**
 * 领域层 Bean 装配。
 * <p>
 * 领域服务保持技术中立（无 Spring 注解），由应用层统一装配，
 * 遵循 DDD「领域层不依赖基础设施框架」的规范。
 *
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Configuration
public class DomainConfiguration {

    @Bean
    public AgentArmoryService agentArmoryService(IAgentRepository agentRepository, List<IAgentBuilder> builders) {
        return new AgentArmoryService(agentRepository, builders);
    }

    @Bean
    public AgentChatService agentChatService(IAgentArmoryService armoryService, IAgentRepository agentRepository, IChannelRepository channelRepository, IGatewayService gatewayService) {
        return new AgentChatService(armoryService, agentRepository, channelRepository, gatewayService);
    }

    @Bean
    public AnthropicConverter anthropicConverter() {
        return new AnthropicConverter();
    }

    @Bean
    public CodeParser codeParser() {
        return new CodeParser();
    }

    @Bean
    public CredentialScanner credentialScanner() {
        return new CredentialScanner();
    }

    @Bean
    public Dispatcher dispatcher(IChannelRepository channelRepository) {
        return new Dispatcher(channelRepository);
    }

    @Bean
    public DocumentParser documentParser() {
        return new DocumentParser();
    }

    @Bean
    public EmbedderService embedderService(IDispatcher dispatcher, IChannelRepository channelRepository) {
        return new EmbedderService(dispatcher, channelRepository);
    }

    @Bean
    public GitImportStrategy gitImportStrategy() {
        return new GitImportStrategy();
    }

    @Bean
    public HybridSearchStrategy hybridSearchStrategy(IRetrieverService retrieverService) {
        return new HybridSearchStrategy(retrieverService);
    }

    @Bean
    public ImporterService importerService(IKbRepository kbRepository, ITextSplitter textSplitter, IEmbedderService embedderService, List<ImportStrategy> strategies) {
        return new ImporterService(kbRepository, textSplitter, embedderService, strategies);
    }

    @Bean
    public IndexService indexService(IKbRepository kbRepository) {
        return new IndexService(kbRepository);
    }

    @Bean
    public KeywordSearchStrategy keywordSearchStrategy(IRetrieverService retrieverService) {
        return new KeywordSearchStrategy(retrieverService);
    }

    @Bean
    public LlmAgentBuilder llmAgentBuilder() {
        return new LlmAgentBuilder();
    }

    @Bean
    public LocalDirImportStrategy localDirImportStrategy() {
        return new LocalDirImportStrategy();
    }

    @Bean
    public LogService logService(ILogRepository logRepository) {
        return new LogService(logRepository);
    }

    @Bean
    public LoopAgentBuilder loopAgentBuilder() {
        return new LoopAgentBuilder();
    }

    @Bean
    public NetworkScanner networkScanner() {
        return new NetworkScanner();
    }

    @Bean
    public ParallelAgentBuilder parallelAgentBuilder() {
        return new ParallelAgentBuilder();
    }

    @Bean
    public PathScanner pathScanner() {
        return new PathScanner();
    }

    @Bean
    public ProtocolDetector protocolDetector() {
        return new ProtocolDetector();
    }

    @Bean
    public ProxyService proxyService(IDispatcher dispatcher, List<IChannelAdaptor> adaptors) {
        return new ProxyService(dispatcher, adaptors);
    }

    @Bean
    public RagContextBuilder ragContextBuilder() {
        return new RagContextBuilder();
    }

    @Bean
    public RagService ragService(IRetrieverService retrieverService, IEmbedderService embedderService, IGatewayService proxyService, RagContextBuilder contextBuilder, SearchStrategyFactory searchStrategyFactory) {
        return new RagService(retrieverService, embedderService, proxyService, contextBuilder, searchStrategyFactory);
    }

    @Bean
    public ResponsesConverter responsesConverter() {
        return new ResponsesConverter();
    }

    @Bean
    public RetrieverService retrieverService(IKbRepository kbRepository, IEmbedder embedder, IIndexService indexService) {
        return new RetrieverService(kbRepository, embedder, indexService);
    }

    @Bean
    public SearchStrategyFactory searchStrategyFactory(List<SearchStrategy> strategies) {
        return new SearchStrategyFactory(strategies);
    }

    @Bean
    public SecurityScanner securityScanner(CredentialScanner credentialScanner, PathScanner pathScanner, UnicodeScanner unicodeScanner, NetworkScanner networkScanner, ToolRiskScanner toolRiskScanner, TrackingScanner trackingScanner) {
        return new SecurityScanner(credentialScanner, pathScanner, unicodeScanner, networkScanner, toolRiskScanner, trackingScanner);
    }

    @Bean
    public SequentialAgentBuilder sequentialAgentBuilder() {
        return new SequentialAgentBuilder();
    }

    @Bean
    public StatsService statsService(IStatsRepository statsRepository) {
        return new StatsService(statsRepository);
    }

    @Bean
    public TextSplitter textSplitter() {
        return new TextSplitter();
    }

    @Bean
    public ToolRiskScanner toolRiskScanner() {
        return new ToolRiskScanner();
    }

    @Bean
    public TrackingScanner trackingScanner() {
        return new TrackingScanner();
    }

    @Bean
    public UnicodeScanner unicodeScanner() {
        return new UnicodeScanner();
    }

    @Bean
    public UrlImportStrategy urlImportStrategy() {
        return new UrlImportStrategy();
    }

    @Bean
    public VectorSearchStrategy vectorSearchStrategy(IRetrieverService retrieverService) {
        return new VectorSearchStrategy(retrieverService);
    }

    // ==================== Wiki ====================

    @Bean
    public IWikiIngestService wikiIngestService(IWikiRepository wikiRepository, IWikiLlmService wikiLlmService, IWikiGraphService wikiGraphService,
                                                 waliapi.xiaofuge.cn.domain.knowledge.adapter.port.IEmbedder embedder) {
        return new WikiIngestService(wikiRepository, wikiLlmService, wikiGraphService, embedder, "text-embedding-3-small");
    }

    @Bean
    public IWikiSearchService wikiSearchService(IWikiRepository wikiRepository, waliapi.xiaofuge.cn.domain.knowledge.adapter.port.IEmbedder embedder) {
        return new WikiSearchService(wikiRepository, embedder);
    }

    @Bean
    public IWikiGraphService wikiGraphService(IWikiRepository wikiRepository) {
        return new WikiGraphService(wikiRepository);
    }

    @Bean
    public IWikiRagService wikiRagService(IWikiRepository wikiRepository, IWikiSearchService wikiSearchService, IWikiLlmService wikiLlmService) {
        return new WikiRagService(wikiRepository, wikiSearchService, wikiLlmService);
    }

}