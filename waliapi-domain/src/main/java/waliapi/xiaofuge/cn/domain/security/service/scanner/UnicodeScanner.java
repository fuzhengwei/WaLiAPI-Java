package waliapi.xiaofuge.cn.domain.security.service.scanner;

import org.springframework.stereotype.Component;

import waliapi.xiaofuge.cn.domain.security.model.entity.SecurityFindingEntity;
import waliapi.xiaofuge.cn.domain.security.service.SecurityScanner;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Unicode 隐写扫描器 — 检测零宽字符、Bidi 控制字符、变体选择符和私有区标签字符。
 * 这些字符可用于隐写攻击（在文本中隐藏不可见信息）或 Unicode 欺骗攻击。
 */
@Component
public class UnicodeScanner implements ISubScanner {

    private static final String CATEGORY = "unicode";
    private static final String RULE_ID = "unicode_steganography";
    private static final String SEVERITY = "medium";

    @Override
    public List<SecurityFindingEntity> scan(String text, String jsonPath, String phase) {
        List<SecurityFindingEntity> findings = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            return findings;
        }

        // 收集所有隐写字符的位置和类型
        List<CharHit> hits = new ArrayList<>();

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            String charType = classifyChar(c);
            if (charType != null) {
                hits.add(new CharHit(c, i, charType));
            }
        }

        if (!hits.isEmpty()) {
            // 合并为一个 finding
            StringBuilder evidence = new StringBuilder();
            StringBuilder desc = new StringBuilder();
            desc.append("Detected ").append(hits.size()).append(" hidden Unicode character(s): ");

            // 统计每种类型出现次数
            java.util.Map<String, Integer> typeCounts = new java.util.LinkedHashMap<>();
            for (CharHit hit : hits) {
                typeCounts.merge(hit.type, 1, Integer::sum);
                if (evidence.length() < 50) {
                    evidence.append(String.format("U+%04X ", (int) hit.ch));
                }
            }

            boolean first = true;
            for (java.util.Map.Entry<String, Integer> entry : typeCounts.entrySet()) {
                if (!first) desc.append(", ");
                desc.append(entry.getValue()).append(" ").append(entry.getKey());
                first = false;
            }
            desc.append(".");

            String maskedEvidence = evidence.toString().trim();
            if (evidence.length() >= 50) {
                maskedEvidence += "...";
            }

            SecurityFindingEntity finding = SecurityFindingEntity.builder()
                    .id(UUID.randomUUID().toString())
                    .phase(phase)
                    .category(CATEGORY)
                    .ruleId(RULE_ID)
                    .severity(SEVERITY)
                    .title("Hidden Unicode Characters Detected")
                    .description(desc.toString())
                    .location(jsonPath)
                    .evidenceMasked(maskedEvidence)
                    .evidenceHash(SecurityScanner.hashEvidence(text))
                    .action("warn")
                    .createdAt(java.time.Instant.now().toString())
                    .build();
            findings.add(finding);
        }

        return findings;
    }

    /**
     * 判断字符是否属于隐写字符。
     *
     * @return 字符类型描述，如果不是隐写字符则返回 null
     */
    private String classifyChar(char c) {
        // 零宽字符
        if (c == '\u200B') return "Zero-Width Space (ZWSP)";
        if (c == '\u200C') return "Zero-Width Non-Joiner (ZWNJ)";
        if (c == '\u200D') return "Zero-Width Joiner (ZWJ)";
        if (c == '\uFEFF') return "Byte Order Mark (BOM)";

        // Bidi 控制字符 U+202A–U+202E
        if (c >= '\u202A' && c <= '\u202E') return "Bidi Control Character";

        // Bidi 隔离字符 U+2066–U+2069
        if (c >= '\u2066' && c <= '\u2069') return "Bidi Isolate Character";

        // 变体选择符 U+FE00–U+FE0F
        if (c >= '\uFE00' && c <= '\uFE0F') return "Variation Selector";

        // 私有区标签字符 U+E000–U+F8FF
        if (c >= '\uE000' && c <= '\uF8FF') return "Private Use Area Character";

        return null;
    }

    private static class CharHit {
        final char ch;
        final int position;
        final String type;

        CharHit(char ch, int position, String type) {
            this.ch = ch;
            this.position = position;
            this.type = type;
        }
    }
}
