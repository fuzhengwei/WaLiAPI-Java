package waliapi.xiaofuge.cn.domain.knowledge.service.importer.strategy;

import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;

/**
 * 文件遍历工具：Git 和 LocalDir 策略共享的目录遍历逻辑。
 * <p>
 * 封装了忽略目录过滤、扩展名过滤、文件大小限制等通用规则。
 */
@Slf4j
public class FileWalker {

    private static final Set<String> IGNORED_DIRS = Set.of(
            ".git", ".svn", ".hg", "node_modules", "target", "build", "dist",
            "__pycache__", ".idea", ".vscode", ".gradle", "out", "bin"
    );
    private static final Set<String> SUPPORTED_EXTS = Set.of(
            "md", "markdown", "txt", "rst",
            "java", "kt", "scala", "py", "rs", "go", "c", "cpp", "h", "hpp",
            "ts", "tsx", "js", "jsx", "mjs",
            "cs", "rb", "php", "swift", "dart",
            "sh", "bash", "sql", "lua",
            "json", "yaml", "yml", "xml", "csv", "toml", "ini", "properties"
    );
    private static final int DEFAULT_MAX_FILE_SIZE = 512 * 1024; // 512KB

    /**
     * 遍历目录，对每个符合条件的文件执行回调。
     *
     * @param rootPath     根目录
     * @param excludedDirs 额外排除的目录名（与内置 IGNORED_DIRS 合并）
     * @param includedFiles 指定包含的扩展名/文件名（null 表示用内置 SUPPORTED_EXTS）
     * @param maxFileSize   单文件最大字节数（<=0 用默认值）
     * @param handler      文件回调
     * @return 处理的文件总数
     */
    public static int walk(Path rootPath, List<String> excludedDirs, List<String> includedFiles,
                           Integer maxFileSize, FileHandler handler) {
        if (!Files.isDirectory(rootPath)) {
            log.error("目录不存在: {}", rootPath);
            return 0;
        }

        int maxSize = maxFileSize != null && maxFileSize > 0 ? maxFileSize : DEFAULT_MAX_FILE_SIZE;
        Set<String> excludeSet = excludedDirs != null ? new HashSet<>(excludedDirs) : new HashSet<>();
        excludeSet.addAll(IGNORED_DIRS);
        Set<String> includeSet = includedFiles != null ? new HashSet<>(includedFiles) : null;

        int totalChunks = 0;
        try {
            List<Path> files = new ArrayList<>();
            Files.walkFileTree(rootPath, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                    String name = dir.getFileName().toString();
                    if (excludeSet.contains(name)) {
                        return FileVisitResult.SKIP_SUBTREE;
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    if (attrs.size() > maxSize) {
                        return FileVisitResult.CONTINUE;
                    }
                    String ext = getExtension(file.toString());
                    if (includeSet != null) {
                        if (!includeSet.contains(ext) && !includeSet.contains(file.getFileName().toString())) {
                            return FileVisitResult.CONTINUE;
                        }
                    } else if (!SUPPORTED_EXTS.contains(ext)) {
                        return FileVisitResult.CONTINUE;
                    }
                    files.add(file);
                    return FileVisitResult.CONTINUE;
                }
            });

            for (Path file : files) {
                try {
                    String content = Files.readString(file);
                    String relativePath = rootPath.relativize(file).toString();
                    String filename = file.getFileName().toString();
                    totalChunks += handler.handle(filename, relativePath, content);
                } catch (Exception e) {
                    log.warn("文件处理失败: {} -> {}", file, e.getMessage());
                }
            }

            log.info("目录遍历完成: {} -> {} 个文件, {} 个分块", rootPath, files.size(), totalChunks);
        } catch (IOException e) {
            log.error("目录遍历失败: {}", rootPath, e);
        }
        return totalChunks;
    }

    /**
     * 递归删除目录
     */
    public static void deleteDirectory(Path path) {
        try {
            Files.walkFileTree(path, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    Files.delete(file);
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                    Files.delete(dir);
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException ignored) {
        }
    }

    private static String getExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        return dot >= 0 ? filename.substring(dot + 1).toLowerCase() : "";
    }

    @FunctionalInterface
    public interface FileHandler {
        /**
         * 处理单个文件
         *
         * @return 产生的分块数
         */
        int handle(String filename, String relativePath, String content);
    }
}
