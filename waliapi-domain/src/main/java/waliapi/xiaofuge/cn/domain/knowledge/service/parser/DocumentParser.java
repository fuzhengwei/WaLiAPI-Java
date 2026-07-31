package waliapi.xiaofuge.cn.domain.knowledge.service.parser;
import waliapi.xiaofuge.cn.domain.knowledge.service.IDocumentParser;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.IOException;
import java.util.Set;

/**
 * 文档解析器
 * 对应 Rust 版 parser.rs
 * <p>
 * 按文件扩展名分类解析：Markdown / Code / Structured / PlainText / PDF
 */
@Slf4j
public class DocumentParser implements IDocumentParser {

    @Data
    public static class ParsedContent {
        /** 内容类型 */
        private String type;  // MARKDOWN / CODE / STRUCTURED / PLAIN_TEXT / PDF
        /** 解析后的纯文本 */
        private String text;
        /** 代码语言（仅 CODE 类型） */
        private String language;
        /** 原始文件名 */
        private String filename;
    }

    private static final Set<String> MARKDOWN_EXTS = Set.of("md", "markdown", "mdx");
    private static final Set<String> CODE_EXTS = Set.of(
            "ts", "tsx", "js", "jsx", "mjs",
            "py", "rs", "go", "java", "kt", "scala",
            "c", "cpp", "cc", "h", "hpp",
            "cs", "rb", "php", "swift", "dart",
            "sh", "bash", "zsh", "ps1",
            "sql", "lua", "r", "jl"
    );
    private static final Set<String> STRUCTURED_EXTS = Set.of("json", "yaml", "yml", "xml", "csv", "tsv", "toml", "ini", "properties");
    private static final Set<String> PDF_EXTS = Set.of("pdf");

    /**
     * 解析文件（字节数组）
     */
    public ParsedContent parseFile(String filename, byte[] content) {
        String ext = getExtension(filename);
        ParsedContent result = new ParsedContent();
        result.setFilename(filename);

        if (PDF_EXTS.contains(ext)) {
            result.setType("PDF");
            result.setText(parsePdf(content));
            return result;
        }

        // 其他类型按文本处理
        String text = new String(content, java.nio.charset.StandardCharsets.UTF_8);
        return parseText(filename, text, ext);
    }

    /**
     * 解析文件（文本内容）
     */
    public ParsedContent parseFile(String filename, String content) {
        String ext = getExtension(filename);
        ParsedContent result = new ParsedContent();
        result.setFilename(filename);
        return parseText(filename, content, ext);
    }

    private ParsedContent parseText(String filename, String text, String ext) {
        ParsedContent result = new ParsedContent();
        result.setFilename(filename);

        if (MARKDOWN_EXTS.contains(ext)) {
            result.setType("MARKDOWN");
            result.setText(text);
        } else if (CODE_EXTS.contains(ext)) {
            result.setType("CODE");
            result.setText(text);
            result.setLanguage(detectLanguage(ext));
        } else if (STRUCTURED_EXTS.contains(ext)) {
            result.setType("STRUCTURED");
            result.setText(text);
        } else if (PDF_EXTS.contains(ext)) {
            // PDF 作为文本处理（如果是字节数组应该走 parseFile(byte[])）
            result.setType("PDF");
            result.setText(text);
        } else {
            result.setType("PLAIN_TEXT");
            result.setText(text);
        }

        return result;
    }

    /**
     * PDF 解析：使用 Apache PDFBox 提取文本
     */
    private String parsePdf(byte[] content) {
        try (var document = Loader.loadPDF(content)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            return stripper.getText(document).trim();
        } catch (IOException e) {
            log.error("PDF 解析失败", e);
            return "";
        }
    }

    /**
     * 获取文件扩展名（小写）
     */
    private String getExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
    }

    /**
     * 根据扩展名推断编程语言
     */
    private String detectLanguage(String ext) {
        return switch (ext) {
            case "ts", "tsx" -> "typescript";
            case "js", "jsx", "mjs" -> "javascript";
            case "py" -> "python";
            case "rs" -> "rust";
            case "go" -> "go";
            case "java" -> "java";
            case "kt" -> "kotlin";
            case "scala" -> "scala";
            case "c", "h" -> "c";
            case "cpp", "cc", "hpp" -> "cpp";
            case "cs" -> "csharp";
            case "rb" -> "ruby";
            case "php" -> "php";
            case "swift" -> "swift";
            case "dart" -> "dart";
            case "sh", "bash", "zsh" -> "shell";
            case "ps1" -> "powershell";
            case "sql" -> "sql";
            case "lua" -> "lua";
            case "r" -> "r";
            case "jl" -> "julia";
            default -> "text";
        };
    }
}
