package waliapi.xiaofuge.cn.domain.knowledge.service.importer.strategy;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.nio.file.Paths;

/**
 * 本地目录导入策略
 * <p>
 * 遍历本地目录下的文件，分块后导入知识库。
 */
@Slf4j
@Component
public class LocalDirImportStrategy implements ImportStrategy {

    @Override
    public String getSourceType() {
        return "local_dir";
    }

    @Override
    public int importSource(String kbId, String sourceId, ImportContext context, ImportParams params) {
        int totalChunks = FileWalker.walk(Paths.get(params.getDirPath()),
                params.getExcludedDirs(), params.getIncludedFiles(), params.getMaxFileSize(),
                (filename, relativePath, content) ->
                        context.importContent(kbId, filename, "local_dir", relativePath, content));

        context.saveSource(kbId, null, "local_dir");
        log.info("本地目录导入完成: {} -> {} 个分块", params.getDirPath(), totalChunks);
        return totalChunks;
    }
}
