package waliapi.xiaofuge.cn.domain.knowledge.service;

import com.alibaba.fastjson.JSON;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import waliapi.xiaofuge.cn.domain.knowledge.adapter.port.IKbRepository;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.KbChunkEntity;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.KbDocumentEntity;
import waliapi.xiaofuge.cn.domain.knowledge.model.valobj.ChunkConfigVO;
import waliapi.xiaofuge.cn.domain.knowledge.model.valobj.ChunkMetadataVO;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 多源导入服务
 * 对应 Rust 版 importer.rs
 * <p>
 * 支持: Git 仓库克隆 / URL 抓取 / 本地目录遍历
 */
@Slf4j
@Component
public class ImporterService {

    private final IKbRepository kbRepository;
    private final TextSplitter textSplitter;
    private final EmbedderService embedderService;
    private final HttpClient httpClient;

    private static final int DEFAULT_MAX_FILE_SIZE = 512 * 1024; // 512KB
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

    public ImporterService(IKbRepository kbRepository, TextSplitter textSplitter, EmbedderService embedderService) {
        this.kbRepository = kbRepository;
        this.textSplitter = textSplitter;
        this.embedderService = embedderService;
        this.httpClient = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    /**
     * Git 仓库导入
     */
    public int importGitRepo(String kbId, String sourceId, String repoUrl, String branch,
                              String token, List<String> excludedDirs, List<String> includedFiles,
                              int maxFileSize) {
        Path tempDir = null;
        try {
            tempDir = Files.createTempDirectory("waliapi-git-");
            String cloneUrl = repoUrl;
            if (token != null && !token.isBlank()) {
                // 在 URL 中插入 token (支持 https://)
                cloneUrl = repoUrl.replace("https://", "https://" + token + "@");
            }

            String branchArg = branch != null && !branch.isBlank() ? branch : "main";
            List<String> cmd = List.of("git", "clone", "--depth", "1", "--branch", branchArg, cloneUrl, tempDir.toString());

            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.redirectErrorStream(true);
            Process process = pb.start();
            int exitCode = process.waitFor();
            if (exitCode != 0) {
                String error = new String(process.getInputStream().readAllBytes());
                log.error("Git 克隆失败: {}", error);
                return 0;
            }

            return importLocalDir(kbId, sourceId, tempDir.toString(), excludedDirs, includedFiles, maxFileSize);
        } catch (Exception e) {
            log.error("Git 仓库导入失败: {}", repoUrl, e);
            return 0;
        } finally {
            if (tempDir != null) {
                deleteDirectory(tempDir);
            }
        }
    }

    /**
     * URL 抓取
     */
    public int importUrl(String kbId, String sourceId, String url) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("User-Agent", "WaLiAPI/1.0")
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.error("URL 抓取失败: {} -> HTTP {}", url, response.statusCode());
                return 0;
            }

            String content = response.body();
            String filename = extractFilenameFromUrl(url);

            // 创建文档记录
            KbDocumentEntity doc = createDocument(kbId, filename, "url", url);
            kbRepository.saveDoc(doc);

            // 分块
            ChunkConfigVO config = ChunkConfigVO.builder().build();
            ChunkMetadataVO metadata = ChunkMetadataVO.builder()
                    .filePath(url)
                    .build();

            List<KbChunkEntity> chunks = textSplitter.splitText(content, config, metadata);
            for (KbChunkEntity chunk : chunks) {
                chunk.setKbId(kbId);
                chunk.setDocId(doc.getId());
            }
            embedAndSave(kbId, chunks);
            kbRepository.saveChunkBatch(chunks);

            // 更新文档状态
            kbRepository.updateDocStatus(doc.getId(), "ready", null);

            // 保存来源
            kbRepository.saveSource(kbId, doc.getId(), null, "url");

            log.info("URL 导入完成: {} -> {} 个分块", url, chunks.size());
            return chunks.size();
        } catch (Exception e) {
            log.error("URL 抓取失败: {}", url, e);
            return 0;
        }
    }

    /**
     * 本地目录导入
     */
    public int importLocalDir(String kbId, String sourceId, String dirPath,
                               List<String> excludedDirs, List<String> includedFiles,
                               int maxFileSize) {
        Path rootPath = Paths.get(dirPath);
        if (!Files.isDirectory(rootPath)) {
            log.error("目录不存在: {}", dirPath);
            return 0;
        }

        int maxSize = maxFileSize > 0 ? maxFileSize : DEFAULT_MAX_FILE_SIZE;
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

                    // 创建文档
                    KbDocumentEntity doc = createDocument(kbId, filename, "local_dir", relativePath);
                    kbRepository.saveDoc(doc);

                    // 分块
                    ChunkConfigVO config = ChunkConfigVO.builder().build();
                    ChunkMetadataVO metadata = ChunkMetadataVO.builder()
                            .filePath(relativePath)
                            .build();

                    List<KbChunkEntity> chunks = textSplitter.splitText(content, config, metadata);
                    for (KbChunkEntity chunk : chunks) {
                        chunk.setKbId(kbId);
                        chunk.setDocId(doc.getId());
                    }
                    embedAndSave(kbId, chunks);
                    kbRepository.saveChunkBatch(chunks);

                    // 更新文档状态
                    kbRepository.updateDocStatus(doc.getId(), "ready", null);

                    totalChunks += chunks.size();
                } catch (Exception e) {
                    log.warn("文件处理失败: {} -> {}", file, e.getMessage());
                }
            }

            // 保存来源
            kbRepository.saveSource(kbId, null, null, "local_dir");

            log.info("目录导入完成: {} -> {} 个文件, {} 个分块", dirPath, files.size(), totalChunks);
        } catch (IOException e) {
            log.error("目录遍历失败: {}", dirPath, e);
        }
        return totalChunks;
    }

    /**
     * 对分块进行 embedding 并设置向量
     */
    private void embedAndSave(String kbId, List<KbChunkEntity> chunks) {
        if (chunks.isEmpty()) return;
        try {
            var kb = kbRepository.findKbById(kbId);
            String embeddingModel = kb != null && kb.getEmbeddingModel() != null ? kb.getEmbeddingModel() : "text-embedding-3-small";
            for (KbChunkEntity chunk : chunks) {
                try {
                    float[] embedding = embedderService.embed(chunk.getContent(), embeddingModel);
                    chunk.setEmbedding(serializeEmbedding(embedding));
                } catch (Exception e) {
                    log.warn("分块 embedding 失败: {} -> {}", chunk.getId(), e.getMessage());
                }
            }
        } catch (Exception e) {
            log.warn("embedding 批处理失败: {}", e.getMessage());
        }
    }

    private byte[] serializeEmbedding(float[] embedding) {
        java.nio.ByteBuffer buffer = java.nio.ByteBuffer.allocate(embedding.length * 4);
        buffer.order(java.nio.ByteOrder.LITTLE_ENDIAN);
        for (float f : embedding) {
            buffer.putFloat(f);
        }
        return buffer.array();
    }

    // ==================== 辅助方法 ====================

    private KbDocumentEntity createDocument(String kbId, String name, String sourceType, String sourcePath) {
        String now = OffsetDateTime.now().toString();
        return KbDocumentEntity.builder()
                .kbId(kbId)
                .name(name)
                .sourceType(sourceType)
                .sourcePath(sourcePath)
                .status("processing")
                .chunkCount(0)
                .totalTokens(0L)
                .createdAt(now)
                .updatedAt(now)
                .build();
    }

    private String getExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        return dot >= 0 ? filename.substring(dot + 1).toLowerCase() : "";
    }

    private String extractFilenameFromUrl(String url) {
        try {
            String path = URI.create(url).getPath();
            int slash = path.lastIndexOf('/');
            String name = slash >= 0 ? path.substring(slash + 1) : path;
            return name.isEmpty() ? "imported_url" : name;
        } catch (Exception e) {
            return "imported_url";
        }
    }

    private void deleteDirectory(Path path) {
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
}
