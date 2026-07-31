package waliapi.xiaofuge.cn.domain.knowledge.service.importer;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import waliapi.xiaofuge.cn.domain.knowledge.adapter.port.IKbRepository;
import waliapi.xiaofuge.cn.domain.knowledge.service.IEmbedderService;
import waliapi.xiaofuge.cn.domain.knowledge.service.IImporterService;
import waliapi.xiaofuge.cn.domain.knowledge.service.ITextSplitter;
import waliapi.xiaofuge.cn.domain.knowledge.service.importer.strategy.ImportContext;
import waliapi.xiaofuge.cn.domain.knowledge.service.importer.strategy.ImportParams;
import waliapi.xiaofuge.cn.domain.knowledge.service.importer.strategy.ImportStrategy;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

// 需要持有底层服务引用以创建 ImportContext

/**
 * 多源导入服务（编排角色）
 * <p>
 * 持有各 ImportStrategy 实现，根据 sourceType 路由到对应策略。
 * 自身不包含导入逻辑，仅负责分发。
 */
@Slf4j
@Component
public class ImporterService implements IImporterService {

    private final Map<String, ImportStrategy> strategyMap;
    private final IKbRepository kbRepository;
    private final ITextSplitter textSplitter;
    private final IEmbedderService embedderService;

    public ImporterService(IKbRepository kbRepository, ITextSplitter textSplitter,
                           IEmbedderService embedderService,
                           List<ImportStrategy> strategies) {
        this.kbRepository = kbRepository;
        this.textSplitter = textSplitter;
        this.embedderService = embedderService;

        // 构建策略注册表
        this.strategyMap = new HashMap<>();
        for (ImportStrategy strategy : strategies) {
            strategyMap.put(strategy.getSourceType(), strategy);
        }

        log.info("导入策略注册完成: {}", strategyMap.keySet());
    }

    @Override
    public int importSource(String kbId, String sourceId, String sourceType,
                            String repoUrl, String branch, String token,
                            String url, String dirPath,
                            List<String> excludedDirs, List<String> includedFiles,
                            Integer maxFileSize) {
        ImportStrategy strategy = strategyMap.get(sourceType);
        if (strategy == null) {
            log.error("不支持的来源类型: {}", sourceType);
            return 0;
        }

        ImportParams params = ImportParams.builder()
                .repoUrl(repoUrl)
                .branch(branch)
                .token(token)
                .url(url)
                .dirPath(dirPath)
                .excludedDirs(excludedDirs)
                .includedFiles(includedFiles)
                .maxFileSize(maxFileSize)
                .build();

        // 每次导入创建新的 ImportContext（持有底层服务引用）
        ImportContext context = new ImportContext(
                this.kbRepository, this.textSplitter, this.embedderService);

        return strategy.importSource(kbId, sourceId, context, params);
    }
}
