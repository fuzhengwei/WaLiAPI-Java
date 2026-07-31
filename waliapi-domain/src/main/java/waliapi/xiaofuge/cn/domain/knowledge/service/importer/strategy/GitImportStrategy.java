package waliapi.xiaofuge.cn.domain.knowledge.service.importer.strategy;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Git 仓库导入策略
 * <p>
 * 克隆远程仓库到临时目录，然后通过 FileWalker 遍历文件并导入。
 */
@Slf4j
@Component
public class GitImportStrategy implements ImportStrategy {

    @Override
    public String getSourceType() {
        return "git";
    }

    @Override
    public int importSource(String kbId, String sourceId, ImportContext context, ImportParams params) {
        Path tempDir = null;
        try {
            tempDir = Files.createTempDirectory("waliapi-git-");
            String cloneUrl = params.getRepoUrl();
            if (params.getToken() != null && !params.getToken().isBlank()) {
                cloneUrl = params.getRepoUrl().replace("https://", "https://" + params.getToken() + "@");
            }

            String branchArg = params.getBranch() != null && !params.getBranch().isBlank()
                    ? params.getBranch() : "main";
            List<String> cmd = List.of("git", "clone", "--depth", "1", "--branch", branchArg,
                    cloneUrl, tempDir.toString());

            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.redirectErrorStream(true);
            Process process = pb.start();
            int exitCode = process.waitFor();
            if (exitCode != 0) {
                String error = new String(process.getInputStream().readAllBytes());
                log.error("Git 克隆失败: {}", error);
                return 0;
            }

            // 克隆成功后，按本地目录方式遍历导入
            int totalChunks = FileWalker.walk(tempDir, params.getExcludedDirs(),
                    params.getIncludedFiles(), params.getMaxFileSize(),
                    (filename, relativePath, content) ->
                            context.importContent(kbId, filename, "git", relativePath, content));

            context.saveSource(kbId, null, "git");
            log.info("Git 导入完成: {} -> {} 个分块", params.getRepoUrl(), totalChunks);
            return totalChunks;

        } catch (Exception e) {
            log.error("Git 仓库导入失败: {}", params.getRepoUrl(), e);
            return 0;
        } finally {
            if (tempDir != null) {
                FileWalker.deleteDirectory(tempDir);
            }
        }
    }
}
