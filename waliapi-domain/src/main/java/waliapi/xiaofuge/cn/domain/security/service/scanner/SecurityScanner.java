package waliapi.xiaofuge.cn.domain.security.service.scanner;

import waliapi.xiaofuge.cn.domain.security.service.ISecurityScanner;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import waliapi.xiaofuge.cn.domain.security.model.entity.SecurityFindingEntity;
import waliapi.xiaofuge.cn.domain.security.model.entity.SecurityScanResultEntity;
import waliapi.xiaofuge.cn.domain.security.model.valobj.RiskLevelVO;
import waliapi.xiaofuge.cn.domain.security.model.valobj.SecuritySettings;
import waliapi.xiaofuge.cn.domain.security.service.scanner.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
public class SecurityScanner implements ISecurityScanner {

    // ── severity → score 映射 ────────────────────────────────
    private static final Map<String, Integer> SEVERITY_SCORES = new LinkedHashMap<>();
    static {
        SEVERITY_SCORES.put("info", 1);
        SEVERITY_SCORES.put("low", 5);
        SEVERITY_SCORES.put("medium", 15);
        SEVERITY_SCORES.put("high", 40);
        SEVERITY_SCORES.put("critical", 100);
    }

    // ── 子扫描器（由构造器注入，消除 Spring 单例与手动 new 并存的矛盾）──
    private final CredentialScanner credentialScanner;
    private final PathScanner pathScanner;
    private final UnicodeScanner unicodeScanner;
    private final NetworkScanner networkScanner;
    private final ToolRiskScanner toolRiskScanner;
    private final TrackingScanner trackingScanner;

    public SecurityScanner(CredentialScanner credentialScanner,
                           PathScanner pathScanner,
                           UnicodeScanner unicodeScanner,
                           NetworkScanner networkScanner,
                           ToolRiskScanner toolRiskScanner,
                           TrackingScanner trackingScanner) {
        this.credentialScanner = credentialScanner;
        this.pathScanner = pathScanner;
        this.unicodeScanner = unicodeScanner;
        this.networkScanner = networkScanner;
        this.toolRiskScanner = toolRiskScanner;
        this.trackingScanner = trackingScanner;
    }

    /**
     * 执行安全扫描。
     *
     * @param body     请求/响应体（JSON 字符串）
     * @param phase    "request" 或 "response"
     * @param settings 安全扫描配置
     * @return 扫描结果
     */
    public SecurityScanResultEntity scan(String body, String phase, SecuritySettings settings) {
        if (body == null || body.isEmpty()) {
            return SecurityScanResultEntity.builder()
                    .riskLevel(RiskLevelVO.CLEAN)
                    .riskScore(0)
                    .summary("Empty body — no findings.")
                    .findings(new ArrayList<>())
                    .blocked(false)
                    .sanitized(false)
                    .build();
        }

        if (!settings.isEnabled()) {
            return SecurityScanResultEntity.builder()
                    .riskLevel(RiskLevelVO.CLEAN)
                    .riskScore(0)
                    .summary("Security scanner is disabled.")
                    .findings(new ArrayList<>())
                    .blocked(false)
                    .sanitized(false)
                    .build();
        }

        List<SecurityFindingEntity> findings = new ArrayList<>();

        // 1. 解析 JSON 并递归遍历所有字符串值
        try {
            Object parsed = JSON.parse(body);
            walkJson(parsed, "$", phase, settings, findings);
        } catch (Exception e) {
            // JSON 解析失败 — 退化为对原始文本扫描
            runAllScanners(body, "$raw", phase, settings, findings);
        }

        // 2. 对原始文本也运行一次扫描（捕获非 JSON 嵌入的模式）
        runAllScanners(body, "$raw", phase, settings, findings);

        // 3. 去重（相同 ruleId + 相同 evidenceHash 的只保留一条）
        List<SecurityFindingEntity> deduped = deduplicate(findings);

        // 4. 计算 risk score
        int riskScore = calculateRiskScore(deduped);
        RiskLevelVO riskLevel = RiskLevelVO.fromScore(riskScore);

        // 5. 根据 mode 决定动作
        boolean blocked = false;
        String blockedReason = null;
        boolean sanitized = false;

        String mode = settings.getMode();
        if (mode == null) {
            mode = "audit";
        }

        switch (mode) {
            case "block":
                if (riskLevel == RiskLevelVO.CRITICAL && settings.isBlockOnCritical()) {
                    blocked = true;
                    blockedReason = "Critical security finding detected — request blocked.";
                } else if (riskLevel == RiskLevelVO.HIGH) {
                    blocked = true;
                    blockedReason = "High-severity security finding detected — request blocked.";
                }
                break;
            case "redact":
                if (settings.isRedactSecrets()) {
                    sanitized = true;
                }
                break;
            case "warn":
                // 只记录，不阻断
                break;
            case "audit":
            default:
                // 审计模式：仅记录
                break;
        }

        // 设置每条 finding 的 action
        for (SecurityFindingEntity f : deduped) {
            switch (mode) {
                case "block":
                    f.setAction(blocked ? "block" : "warn");
                    break;
                case "redact":
                    f.setAction("redact");
                    break;
                case "warn":
                    f.setAction("warn");
                    break;
                default:
                    f.setAction("allow");
                    break;
            }
        }

        // 6. 生成摘要
        String summary = summarize(deduped);

        return SecurityScanResultEntity.builder()
                .riskLevel(riskLevel)
                .riskScore(riskScore)
                .summary(summary)
                .findings(deduped)
                .blocked(blocked)
                .blockedReason(blockedReason)
                .sanitized(sanitized)
                .build();
    }

    // ── JSON 递归遍历 ────────────────────────────────────────

    private void walkJson(Object node, String path, String phase,
                          SecuritySettings settings, List<SecurityFindingEntity> findings) {
        if (node == null) {
            return;
        }

        if (node instanceof String) {
            // 字符串值 — 运行所有子扫描器
            runAllScanners((String) node, path, phase, settings, findings);
        } else if (node instanceof JSONObject) {
            JSONObject obj = (JSONObject) node;
            for (Map.Entry<String, Object> entry : obj.entrySet()) {
                String childPath = path + "." + entry.getKey();
                walkJson(entry.getValue(), childPath, phase, settings, findings);
            }
        } else if (node instanceof JSONArray) {
            JSONArray arr = (JSONArray) node;
            for (int i = 0; i < arr.size(); i++) {
                String childPath = path + "[" + i + "]";
                walkJson(arr.get(i), childPath, phase, settings, findings);
            }
        }
        // 数字、布尔等不扫描
    }

    // ── 运行所有已启用的子扫描器 ──────────────────────────────

    private void runAllScanners(String text, String jsonPath, String phase,
                                SecuritySettings settings, List<SecurityFindingEntity> findings) {
        // CredentialScanner 始终运行
        findings.addAll(credentialScanner.scan(text, jsonPath, phase));

        // PathScanner 始终运行
        findings.addAll(pathScanner.scan(text, jsonPath, phase));

        // UnicodeScanner
        if (settings.isScanUnicode()) {
            findings.addAll(unicodeScanner.scan(text, jsonPath, phase));
        }

        // NetworkScanner
        if (settings.isScanNetwork()) {
            findings.addAll(networkScanner.scan(text, jsonPath, phase));
        }

        // ToolRiskScanner
        if (settings.isScanTools()) {
            findings.addAll(toolRiskScanner.scan(text, jsonPath, phase));
        }

        // TrackingScanner — 只在扫描 response 时运行（除非 scanResponse 为 true 时 request 也扫描）
        // scanResponse=true 表示也扫描响应中的追踪/指纹
        if (settings.isScanResponse()) {
            findings.addAll(trackingScanner.scan(text, jsonPath, phase));
        }
    }

    // ── 风险分数计算 ─────────────────────────────────────────

    private int calculateRiskScore(List<SecurityFindingEntity> findings) {
        int score = 0;
        for (SecurityFindingEntity f : findings) {
            Integer sevScore = SEVERITY_SCORES.get(f.getSeverity());
            if (sevScore != null) {
                score += sevScore;
            }
        }
        return score;
    }

    // ── 去重 ─────────────────────────────────────────────────

    private List<SecurityFindingEntity> deduplicate(List<SecurityFindingEntity> findings) {
        Map<String, SecurityFindingEntity> seen = new LinkedHashMap<>();
        for (SecurityFindingEntity f : findings) {
            String key = f.getRuleId() + ":" + f.getEvidenceHash() + ":" + f.getLocation();
            if (!seen.containsKey(key)) {
                seen.put(key, f);
            }
        }
        return new ArrayList<>(seen.values());
    }

    // ── 摘要生成 ─────────────────────────────────────────────

    private String summarize(List<SecurityFindingEntity> findings) {
        if (findings.isEmpty()) {
            return "No security findings.";
        }

        // 按 category 分组计数
        Map<String, Integer> categoryCounts = new LinkedHashMap<>();
        for (SecurityFindingEntity f : findings) {
            categoryCounts.merge(f.getCategory(), 1, Integer::sum);
        }

        StringBuilder sb = new StringBuilder("Found ");
        boolean first = true;
        for (Map.Entry<String, Integer> entry : categoryCounts.entrySet()) {
            if (!first) {
                sb.append(", ");
            }
            sb.append(entry.getValue()).append(" ").append(entry.getKey());
            if (entry.getValue() != 1) {
                sb.append("(s)");
            }
            first = false;
        }
        sb.append(".");

        return sb.toString();
    }

    // ── 证据掩码 ─────────────────────────────────────────────

    /**
     * 对证据文本进行掩码处理，防止敏感信息泄露。
     * <ul>
     *   <li>API Key (sk-..., key-..., AIza...): 保留前4后4，中间 *** </li>
     *   <li>JWT (eyJ...): 保留前10字符，后面 ***</li>
     *   <li>PEM 私钥: 只显示 "-----BEGIN PRIVATE KEY----- [REDACTED]"</li>
     *   <li>其他: 保留前20字符，后面 ***</li>
     * </ul>
     */
    public static String maskEvidence(String evidence) {
        if (evidence == null || evidence.isEmpty()) {
            return "";
        }

        // PEM 私钥
        if (evidence.contains("-----BEGIN") && evidence.contains("PRIVATE KEY")) {
            return "-----BEGIN PRIVATE KEY----- [REDACTED]";
        }

        // OpenAI API Key
        if (evidence.startsWith("sk-") && evidence.length() > 8) {
            return evidence.substring(0, 4) + "***" + evidence.substring(evidence.length() - 4);
        }

        // Generic API Key
        if (evidence.startsWith("key-") && evidence.length() > 8) {
            return evidence.substring(0, 4) + "***" + evidence.substring(evidence.length() - 4);
        }

        // Google API Key
        if (evidence.startsWith("AIza") && evidence.length() > 8) {
            return evidence.substring(0, 4) + "***" + evidence.substring(evidence.length() - 4);
        }

        // AWS Access Key
        if (evidence.startsWith("AKIA") && evidence.length() > 8) {
            return evidence.substring(0, 4) + "***" + evidence.substring(evidence.length() - 4);
        }

        // GitHub PAT
        if (evidence.startsWith("ghp_") && evidence.length() > 8) {
            return evidence.substring(0, 4) + "***" + evidence.substring(evidence.length() - 4);
        }

        // Slack Token
        if (evidence.startsWith("xox") && evidence.length() > 8) {
            return evidence.substring(0, 4) + "***" + evidence.substring(evidence.length() - 4);
        }

        // JWT Token
        if (evidence.startsWith("eyJ") && evidence.length() > 10) {
            return evidence.substring(0, 10) + "***";
        }

        // 通用：保留前20字符
        if (evidence.length() > 20) {
            return evidence.substring(0, 20) + "***";
        }

        // 太短的不掩码
        return evidence;
    }

    // ── 证据哈希 ─────────────────────────────────────────────

    /**
     * 计算证据的 SHA-256 哈希，用于去重和审计追踪。
     */
    public static String hashEvidence(String evidence) {
        if (evidence == null || evidence.isEmpty()) {
            return "";
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(evidence.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 是 JDK 内置算法，理论上不会抛出
            return Integer.toHexString(evidence.hashCode());
        }
    }
}
