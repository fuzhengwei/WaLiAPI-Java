package waliapi.xiaofuge.cn.domain.knowledge.service.chunk;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.KbChunkEntity;
import waliapi.xiaofuge.cn.domain.knowledge.model.valobj.ChunkConfigVO;
import waliapi.xiaofuge.cn.domain.knowledge.model.valobj.ChunkMetadataVO;
import waliapi.xiaofuge.cn.domain.knowledge.service.ITextSplitter;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 文本分块服务
 * 对应 Rust 版 text_splitter 模块
 * <p>
 * 负责将原始文本或 Markdown 文档按近似 token 数切分为多个分块，
 * 保留上下文重叠区域，并为每个分块附加元数据。
 */
@Slf4j
@Component
public class TextSplitter implements ITextSplitter {

    /** ASCII 字符与 token 的近似比率（~4 字符/token） */
    private static final double ASCII_CHARS_PER_TOKEN = 4.0;

    /** 非 ASCII 字符与 token 的近似比率（~2 字符/token） */
    private static final double NON_ASCII_CHARS_PER_TOKEN = 2.0;

    /**
     * 分发器：根据文件类型选择合适的分块策略
     *
     * @param content   原始内容
     * @param fileType  文件类型（md/markdown/txt/java/py 等）
     * @param config    分块配置
     * @param metadata  元数据模板
     * @return 分块列表
     */
    public List<KbChunkEntity> split(String content, String fileType, ChunkConfigVO config, ChunkMetadataVO metadata) {
        if (content == null || content.isBlank()) {
            return List.of();
        }

        if (config == null) {
            config = ChunkConfigVO.builder().build();
        }

        if (fileType == null) {
            fileType = "";
        }

        String lowerType = fileType.toLowerCase();
        if (lowerType.equals("md") || lowerType.equals("markdown")) {
            return splitMarkdown(content, config, metadata);
        }
        return splitText(content, config, metadata);
    }

    /**
     * 按近似 token 数切分文本
     * 在切分边界优先选择换行符、句号、空格等自然分隔点
     *
     * @param content  原始文本
     * @param config   分块配置
     * @param metadata 元数据模板
     * @return 分块列表
     */
    public List<KbChunkEntity> splitText(String content, ChunkConfigVO config, ChunkMetadataVO metadata) {
        List<KbChunkEntity> chunks = new ArrayList<>();
        if (content == null || content.isBlank()) {
            return chunks;
        }

        int chunkSize = config.getChunkSize();
        int overlap = config.getChunkOverlap();
        int totalLen = content.length();

        int start = 0;
        int index = 0;

        while (start < totalLen) {
            int end = Math.min(start + chunkSize, totalLen);

            // 尝试在自然边界处切分
            if (end < totalLen) {
                end = findNaturalBoundary(content, start, end);
            }

            String chunkContent = content.substring(start, end);
            int tokenCount = estimateTokens(chunkContent);

            KbChunkEntity chunk = KbChunkEntity.builder()
                    .id(UUID.randomUUID().toString())
                    .content(chunkContent)
                    .chunkIndex(index)
                    .tokenCount(tokenCount)
                    .chunkType("text")
                    .language(metadata != null ? metadata.getLanguage() : null)
                    .metadata(metadata != null ? metadataToString(metadata, start, end) : null)
                    .build();

            chunks.add(chunk);

            // 计算下一个起始位置（含重叠）
            if (end >= totalLen) {
                break;
            }
            start = Math.max(end - overlap, start + 1);
            index++;
        }

        log.info("splitText: 切分完成, 总长度={}, 分块数={}", totalLen, chunks.size());
        return chunks;
    }

    /**
     * 按 Markdown 标题切分
     * 先按标题层级分块，超过 chunkSize 的大段再用 splitText 二次切分
     *
     * @param content  Markdown 内容
     * @param config   分块配置
     * @param metadata 元数据模板
     * @return 分块列表
     */
    public List<KbChunkEntity> splitMarkdown(String content, ChunkConfigVO config, ChunkMetadataVO metadata) {
        List<KbChunkEntity> chunks = new ArrayList<>();
        if (content == null || content.isBlank()) {
            return chunks;
        }

        int chunkSize = config.getChunkSize();
        String[] lines = content.split("\n", -1);
        StringBuilder currentSection = new StringBuilder();
        String currentHeading = "";
        int index = 0;

        for (String line : lines) {
            // 检测标题行
            if (line.startsWith("#")) {
                // 保存前一个 section
                if (currentSection.length() > 0) {
                    String sectionText = currentSection.toString();
                    if (estimateTokens(sectionText) > chunkSize / 4) {
                        // 大段用 splitText 二次切分
                        ChunkMetadataVO sectionMeta = copyMetadata(metadata);
                        sectionMeta.setHeading(currentHeading);
                        List<KbChunkEntity> subChunks = splitText(sectionText, config, sectionMeta);
                        for (KbChunkEntity sc : subChunks) {
                            sc.setChunkIndex(index++);
                            sc.setChunkType("heading");
                            chunks.add(sc);
                        }
                    } else {
                        // 小段直接作为一个分块
                        chunks.add(buildChunk(sectionText, index++, "heading", currentHeading, metadata));
                    }
                    currentSection = new StringBuilder();
                }
                currentHeading = line.trim();
            }
            currentSection.append(line).append("\n");
        }

        // 处理最后一个 section
        if (currentSection.length() > 0) {
            String sectionText = currentSection.toString();
            if (estimateTokens(sectionText) > chunkSize / 4) {
                ChunkMetadataVO sectionMeta = copyMetadata(metadata);
                sectionMeta.setHeading(currentHeading);
                List<KbChunkEntity> subChunks = splitText(sectionText, config, sectionMeta);
                for (KbChunkEntity sc : subChunks) {
                    sc.setChunkIndex(index++);
                    sc.setChunkType("heading");
                    chunks.add(sc);
                }
            } else {
                chunks.add(buildChunk(sectionText, index++, "heading", currentHeading, metadata));
            }
        }

        log.info("splitMarkdown: 切分完成, 分块数={}", chunks.size());
        return chunks;
    }

    /**
     * 估算文本的 token 数
     * ASCII 字符约 4 字符/token，非 ASCII 字符约 2 字符/token
     *
     * @param text 输入文本
     * @return 估算的 token 数
     */
    public int estimateTokens(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }

        int asciiCount = 0;
        int nonAsciiCount = 0;

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c < 128) {
                asciiCount++;
            } else {
                nonAsciiCount++;
            }
        }

        return (int) Math.ceil(asciiCount / ASCII_CHARS_PER_TOKEN + nonAsciiCount / NON_ASCII_CHARS_PER_TOKEN);
    }

    // ==================== 私有方法 ====================

    /**
     * 查找自然切分边界
     * 优先在换行符、句号、空格处切分
     */
    private int findNaturalBoundary(String content, int start, int preferredEnd) {
        // 从 preferredEnd 向前搜索自然边界
        int searchStart = Math.max(start + 1, preferredEnd - 50);
        for (int i = preferredEnd; i >= searchStart; i--) {
            char c = content.charAt(i);
            if (c == '\n' || c == '.' || c == '!' || c == '?' || c == ';') {
                return i + 1;
            }
        }
        // 搜索空格
        for (int i = preferredEnd; i >= searchStart; i--) {
            if (content.charAt(i) == ' ') {
                return i + 1;
            }
        }
        return preferredEnd;
    }

    /**
     * 构建分块实体
     */
    private KbChunkEntity buildChunk(String content, int index, String chunkType, String heading, ChunkMetadataVO metadata) {
        return KbChunkEntity.builder()
                .id(UUID.randomUUID().toString())
                .content(content)
                .chunkIndex(index)
                .tokenCount(estimateTokens(content))
                .chunkType(chunkType)
                .language(metadata != null ? metadata.getLanguage() : null)
                .metadata(metadata != null ? metadataToString(metadata, heading) : null)
                .build();
    }

    /**
     * 复制元数据
     */
    private ChunkMetadataVO copyMetadata(ChunkMetadataVO source) {
        if (source == null) {
            return ChunkMetadataVO.builder().build();
        }
        return ChunkMetadataVO.builder()
                .filePath(source.getFilePath())
                .lineStart(source.getLineStart())
                .lineEnd(source.getLineEnd())
                .heading(source.getHeading())
                .language(source.getLanguage())
                .symbolName(source.getSymbolName())
                .symbolKind(source.getSymbolKind())
                .signature(source.getSignature())
                .build();
    }

    /**
     * 将元数据转换为 JSON 字符串（含行号信息）
     */
    private String metadataToString(ChunkMetadataVO metadata, int start, int end) {
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"filePath\":\"").append(escape(metadata.getFilePath())).append("\"");
        sb.append(",\"lineStart\":").append(start);
        sb.append(",\"lineEnd\":").append(end);
        if (metadata.getHeading() != null) {
            sb.append(",\"heading\":\"").append(escape(metadata.getHeading())).append("\"");
        }
        if (metadata.getLanguage() != null) {
            sb.append(",\"language\":\"").append(escape(metadata.getLanguage())).append("\"");
        }
        if (metadata.getSymbolName() != null) {
            sb.append(",\"symbolName\":\"").append(escape(metadata.getSymbolName())).append("\"");
        }
        if (metadata.getSymbolKind() != null) {
            sb.append(",\"symbolKind\":\"").append(escape(metadata.getSymbolKind())).append("\"");
        }
        if (metadata.getSignature() != null) {
            sb.append(",\"signature\":\"").append(escape(metadata.getSignature())).append("\"");
        }
        sb.append("}");
        return sb.toString();
    }

    /**
     * 将元数据转换为 JSON 字符串（含标题信息）
     */
    private String metadataToString(ChunkMetadataVO metadata, String heading) {
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"filePath\":\"").append(escape(metadata.getFilePath())).append("\"");
        if (heading != null) {
            sb.append(",\"heading\":\"").append(escape(heading)).append("\"");
        }
        if (metadata.getLanguage() != null) {
            sb.append(",\"language\":\"").append(escape(metadata.getLanguage())).append("\"");
        }
        if (metadata.getSymbolName() != null) {
            sb.append(",\"symbolName\":\"").append(escape(metadata.getSymbolName())).append("\"");
        }
        if (metadata.getSymbolKind() != null) {
            sb.append(",\"symbolKind\":\"").append(escape(metadata.getSymbolKind())).append("\"");
        }
        if (metadata.getSignature() != null) {
            sb.append(",\"signature\":\"").append(escape(metadata.getSignature())).append("\"");
        }
        sb.append("}");
        return sb.toString();
    }

    /**
     * JSON 字符串转义
     */
    private String escape(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }
}
