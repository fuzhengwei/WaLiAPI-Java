package waliapi.xiaofuge.cn.domain.knowledge.service.parser;
import waliapi.xiaofuge.cn.domain.knowledge.service.ICodeParser;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 代码符号解析器
 * 对应 Rust 版 code_parser.rs
 * <p>
 * 不依赖 tree-sitter native 库，使用正则匹配提取代码符号边界，
 * 实现符号感知分块（不会把函数/类从中间切断）。
 * <p>
 * 支持 6 种语言: TypeScript/JavaScript/Python/Rust/Go/Java
 */
@Slf4j
public class CodeParser implements ICodeParser {

    /**
     * 解析结果
     */
    @Data
    public static class SymbolInfo {
        /** 符号名称 */
        private String name;
        /** 符号类型: function / class / method / struct / interface / enum */
        private String kind;
        /** 起始行 (0-based) */
        private int startLine;
        /** 结束行 (0-based, 含) */
        private int endLine;
        /** 签名（第一行代码） */
        private String signature;
    }

    /**
     * 解析代码文件，提取符号列表
     *
     * @param code      代码内容
     * @param language  语言: typescript / javascript / python / rust / go / java
     * @return 符号列表
     */
    public List<SymbolInfo> parseSymbols(String code, String language) {
        if (code == null || code.isBlank()) {
            return List.of();
        }

        return switch (language.toLowerCase()) {
            case "typescript", "tsx", "ts" -> parseTypeScript(code);
            case "javascript", "jsx", "js" -> parseJavaScript(code);
            case "python", "py" -> parsePython(code);
            case "rust", "rs" -> parseRust(code);
            case "go" -> parseGo(code);
            case "java" -> parseJava(code);
            default -> List.of();
        };
    }

    /**
     * 根据符号边界分块代码
     * 将代码按符号切分，每个分块包含一个完整符号
     *
     * @param code       代码内容
     * @param language   语言
     * @param maxChunkSize 最大分块大小（字符数）
     * @return 分块列表，每个元素含内容 + 符号元数据
     */
    public List<SymbolChunk> splitBySymbols(String code, String language, int maxChunkSize) {
        List<SymbolInfo> symbols = parseSymbols(code, language);
        if (symbols.isEmpty()) {
            // 无法识别符号，返回整块
            return List.of(new SymbolChunk(code, null, null));
        }

        String[] lines = code.split("\n", -1);
        List<SymbolChunk> chunks = new ArrayList<>();

        for (SymbolInfo sym : symbols) {
            int start = sym.getStartLine();
            int end = Math.min(sym.getEndLine(), lines.length - 1);
            StringBuilder sb = new StringBuilder();
            for (int i = start; i <= end; i++) {
                if (i > start) sb.append("\n");
                sb.append(lines[i]);
            }

            String content = sb.toString();
            // 如果符号内容超过最大分块大小，进一步切分
            if (content.length() > maxChunkSize) {
                // 按行切分
                int currentSize = 0;
                int chunkStart = 0;
                for (int i = 0; i <= end - start; i++) {
                    String line = lines[start + i];
                    if (currentSize + line.length() > maxChunkSize && i > chunkStart) {
                        StringBuilder sub = new StringBuilder();
                        for (int j = chunkStart; j < i; j++) {
                            if (j > chunkStart) sub.append("\n");
                            sub.append(lines[start + j]);
                        }
                        chunks.add(new SymbolChunk(sub.toString(), sym.getName(), sym.getKind()));
                        chunkStart = i;
                        currentSize = 0;
                    }
                    currentSize += line.length() + 1;
                }
                // 剩余部分
                if (chunkStart <= end - start) {
                    StringBuilder sub = new StringBuilder();
                    for (int j = chunkStart; j <= end - start; j++) {
                        if (j > chunkStart) sub.append("\n");
                        sub.append(lines[start + j]);
                    }
                    chunks.add(new SymbolChunk(sub.toString(), sym.getName(), sym.getKind()));
                }
            } else {
                chunks.add(new SymbolChunk(content, sym.getName(), sym.getKind()));
            }
        }

        return chunks;
    }

    /**
     * 符号分块结果
     */
    @Data
    public static class SymbolChunk {
        private final String content;
        private final String symbolName;
        private final String symbolKind;
    }

    // ==================== 语言解析器 ====================

    /**
     * TypeScript 符号提取
     * 匹配: function, class, interface, enum, const arrow functions
     */
    private List<SymbolInfo> parseTypeScript(String code) {
        List<SymbolInfo> symbols = new ArrayList<>();
        String[] lines = code.split("\n", -1);

        Pattern[] patterns = {
            Pattern.compile("^\\s*(export\\s+)?(async\\s+)?function\\s+(\\w+)"),
            Pattern.compile("^\\s*(export\\s+)?(abstract\\s+)?class\\s+(\\w+)"),
            Pattern.compile("^\\s*(export\\s+)?interface\\s+(\\w+)"),
            Pattern.compile("^\\s*(export\\s+)?enum\\s+(\\w+)"),
            Pattern.compile("^\\s*(export\\s+)?const\\s+(\\w+)\\s*="),
        };

        for (int i = 0; i < lines.length; i++) {
            for (Pattern p : patterns) {
                Matcher m = p.matcher(lines[i]);
                if (m.find()) {
                    SymbolInfo sym = new SymbolInfo();
                    String keyword = lines[i].trim().split("\\s+")[0];
                    if (lines[i].contains("function")) {
                        sym.setKind("function");
                        sym.setName(extractName(m, 3));
                    } else if (lines[i].contains("class")) {
                        sym.setKind("class");
                        sym.setName(extractName(m, 3));
                    } else if (lines[i].contains("interface")) {
                        sym.setKind("interface");
                        sym.setName(extractName(m, 2));
                    } else if (lines[i].contains("enum")) {
                        sym.setKind("enum");
                        sym.setName(extractName(m, 2));
                    } else {
                        sym.setKind("function");
                        sym.setName(extractName(m, 2));
                    }
                    sym.setStartLine(i);
                    sym.setSignature(lines[i].trim());
                    sym.setEndLine(findBlockEnd(lines, i));
                    symbols.add(sym);
                    break;
                }
            }
        }
        return symbols;
    }

    /**
     * JavaScript 符号提取（与 TypeScript 类似但无 type 注解）
     */
    private List<SymbolInfo> parseJavaScript(String code) {
        return parseTypeScript(code); // JS 是 TS 的子集，模式兼容
    }

    /**
     * Python 符号提取
     * 匹配: def, class, async def
     */
    private List<SymbolInfo> parsePython(String code) {
        List<SymbolInfo> symbols = new ArrayList<>();
        String[] lines = code.split("\n", -1);

        Pattern funcPattern = Pattern.compile("^(\\s*)(async\\s+)?def\\s+(\\w+)");
        Pattern classPattern = Pattern.compile("^(\\s*)class\\s+(\\w+)");

        for (int i = 0; i < lines.length; i++) {
            Matcher funcM = funcPattern.matcher(lines[i]);
            Matcher classM = classPattern.matcher(lines[i]);

            if (classM.find()) {
                SymbolInfo sym = new SymbolInfo();
                sym.setKind("class");
                sym.setName(classM.group(2));
                sym.setStartLine(i);
                sym.setSignature(lines[i].trim());
                sym.setEndLine(findPythonBlockEnd(lines, i));
                symbols.add(sym);
            } else if (funcM.find()) {
                SymbolInfo sym = new SymbolInfo();
                sym.setKind("function");
                sym.setName(funcM.group(3));
                sym.setStartLine(i);
                sym.setSignature(lines[i].trim());
                sym.setEndLine(findPythonBlockEnd(lines, i));
                symbols.add(sym);
            }
        }
        return symbols;
    }

    /**
     * Rust 符号提取
     * 匹配: fn, struct, enum, trait, impl
     */
    private List<SymbolInfo> parseRust(String code) {
        List<SymbolInfo> symbols = new ArrayList<>();
        String[] lines = code.split("\n", -1);

        Pattern[] patterns = {
            Pattern.compile("^\\s*(pub\\s+)?(async\\s+)?(unsafe\\s+)?fn\\s+(\\w+)"),
            Pattern.compile("^\\s*(pub\\s+)?struct\\s+(\\w+)"),
            Pattern.compile("^\\s*(pub\\s+)?enum\\s+(\\w+)"),
            Pattern.compile("^\\s*(pub\\s+)?trait\\s+(\\w+)"),
            Pattern.compile("^\\s*(pub\\s+)?impl(?:<[^>]+>)?\\s+(\\w+)"),
        };

        for (int i = 0; i < lines.length; i++) {
            for (int pi = 0; pi < patterns.length; pi++) {
                Matcher m = patterns[pi].matcher(lines[i]);
                if (m.find()) {
                    SymbolInfo sym = new SymbolInfo();
                    switch (pi) {
                        case 0 -> { sym.setKind("function"); sym.setName(m.group(4)); }
                        case 1 -> { sym.setKind("struct"); sym.setName(m.group(2)); }
                        case 2 -> { sym.setKind("enum"); sym.setName(m.group(2)); }
                        case 3 -> { sym.setKind("trait"); sym.setName(m.group(2)); }
                        case 4 -> { sym.setKind("impl"); sym.setName(m.group(2)); }
                    }
                    sym.setStartLine(i);
                    sym.setSignature(lines[i].trim());
                    sym.setEndLine(findBraceBlockEnd(lines, i));
                    symbols.add(sym);
                    break;
                }
            }
        }
        return symbols;
    }

    /**
     * Go 符号提取
     * 匹配: func, type struct, type interface
     */
    private List<SymbolInfo> parseGo(String code) {
        List<SymbolInfo> symbols = new ArrayList<>();
        String[] lines = code.split("\n", -1);

        Pattern funcPattern = Pattern.compile("^func\\s+(?:\\([^)]+\\)\\s+)?(\\w+)");
        Pattern typeStructPattern = Pattern.compile("^type\\s+(\\w+)\\s+struct");
        Pattern typeInterfacePattern = Pattern.compile("^type\\s+(\\w+)\\s+interface");

        for (int i = 0; i < lines.length; i++) {
            Matcher funcM = funcPattern.matcher(lines[i]);
            Matcher structM = typeStructPattern.matcher(lines[i]);
            Matcher ifaceM = typeInterfacePattern.matcher(lines[i]);

            if (structM.find()) {
                SymbolInfo sym = new SymbolInfo();
                sym.setKind("struct");
                sym.setName(structM.group(1));
                sym.setStartLine(i);
                sym.setSignature(lines[i].trim());
                sym.setEndLine(findBraceBlockEnd(lines, i));
                symbols.add(sym);
            } else if (ifaceM.find()) {
                SymbolInfo sym = new SymbolInfo();
                sym.setKind("interface");
                sym.setName(ifaceM.group(1));
                sym.setStartLine(i);
                sym.setSignature(lines[i].trim());
                sym.setEndLine(findBraceBlockEnd(lines, i));
                symbols.add(sym);
            } else if (funcM.find()) {
                SymbolInfo sym = new SymbolInfo();
                sym.setKind("function");
                sym.setName(funcM.group(1));
                sym.setStartLine(i);
                sym.setSignature(lines[i].trim());
                sym.setEndLine(findBraceBlockEnd(lines, i));
                symbols.add(sym);
            }
        }
        return symbols;
    }

    /**
     * Java 符号提取
     * 匹配: class, interface, enum, method
     */
    private List<SymbolInfo> parseJava(String code) {
        List<SymbolInfo> symbols = new ArrayList<>();
        String[] lines = code.split("\n", -1);

        Pattern[] patterns = {
            Pattern.compile("^\\s*(public|private|protected|static|final|abstract)*\\s*(class|interface|enum)\\s+(\\w+)"),
            Pattern.compile("^\\s*(public|private|protected|static|final|synchronized|abstract)*\\s+[\\w<>\\[\\],\\s]+\\s+(\\w+)\\s*\\("),
        };

        for (int i = 0; i < lines.length; i++) {
            Matcher typeM = patterns[0].matcher(lines[i]);
            if (typeM.find()) {
                SymbolInfo sym = new SymbolInfo();
                sym.setKind(typeM.group(2));
                sym.setName(typeM.group(3));
                sym.setStartLine(i);
                sym.setSignature(lines[i].trim());
                sym.setEndLine(findBraceBlockEnd(lines, i));
                symbols.add(sym);
                continue;
            }

            Matcher methodM = patterns[1].matcher(lines[i]);
            if (methodM.find()) {
                SymbolInfo sym = new SymbolInfo();
                sym.setKind("method");
                sym.setName(methodM.group(2));
                sym.setStartLine(i);
                sym.setSignature(lines[i].trim());
                sym.setEndLine(findBraceBlockEnd(lines, i));
                symbols.add(sym);
            }
        }
        return symbols;
    }

    // ==================== 辅助方法 ====================

    /**
     * 查找花括号块的结束行（TS/JS/Rust/Go/Java）
     */
    private int findBraceBlockEnd(String[] lines, int startLine) {
        int depth = 0;
        boolean foundOpen = false;
        for (int i = startLine; i < lines.length; i++) {
            for (char c : lines[i].toCharArray()) {
                if (c == '{') { depth++; foundOpen = true; }
                if (c == '}') { depth--; }
                if (foundOpen && depth == 0) return i;
            }
        }
        return lines.length - 1;
    }

    /**
     * 查找花括号块的结束行（通用）
     */
    private int findBlockEnd(String[] lines, int startLine) {
        return findBraceBlockEnd(lines, startLine);
    }

    /**
     * 查找 Python 缩进块的结束行
     */
    private int findPythonBlockEnd(String[] lines, int startLine) {
        if (startLine + 1 >= lines.length) return startLine;

        // 确定定义行的缩进
        String defLine = lines[startLine];
        int defIndent = getIndent(defLine);

        // 找到下一个缩进小于等于 defIndent 的非空行
        for (int i = startLine + 1; i < lines.length; i++) {
            String line = lines[i];
            if (line.isBlank()) continue;
            int indent = getIndent(line);
            if (indent <= defIndent) {
                return i - 1;
            }
        }
        return lines.length - 1;
    }

    /**
     * 获取行首缩进空格数
     */
    private int getIndent(String line) {
        int count = 0;
        for (char c : line.toCharArray()) {
            if (c == ' ') count++;
            else if (c == '\t') count += 4;
            else break;
        }
        return count;
    }

    /**
     * 从 Matcher 中提取指定组的名称，处理可选组
     */
    private String extractName(Matcher m, int group) {
        try {
            return m.group(group);
        } catch (Exception e) {
            return "anonymous";
        }
    }
}
