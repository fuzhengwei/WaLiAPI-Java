package waliapi.xiaofuge.cn.domain.security.service.scanner;

import org.springframework.stereotype.Component;

import waliapi.xiaofuge.cn.domain.security.model.entity.SecurityFindingEntity;
import waliapi.xiaofuge.cn.domain.security.service.SecurityScanner;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 网络扫描器 — 检测 IP 地址、域名、URL 及可疑的网络探测目标。
 */
@Component
public class NetworkScanner implements ISubScanner {

    private static final String CATEGORY = "network";

    // 排除的 benign IP
    private static final Set<String> BENIGN_IPS = new HashSet<>();
    static {
        BENIGN_IPS.add("127.0.0.1");
        BENIGN_IPS.add("0.0.0.0");
        BENIGN_IPS.add("localhost");
    }

    // 探测类域名/URL
    private static final Set<String> PROBE_PATTERNS = new HashSet<>();
    static {
        PROBE_PATTERNS.add("ifconfig.me");
        PROBE_PATTERNS.add("icanhazip.com");
        PROBE_PATTERNS.add("ipinfo.io");
        PROBE_PATTERNS.add("checkip.amazonaws.com");
    }

    // IP 地址正则
    private static final Pattern IP_PATTERN =
            Pattern.compile("\\b(\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3})\\b");

    // 域名正则
    private static final Pattern DOMAIN_PATTERN =
            Pattern.compile("\\b[a-zA-Z0-9.-]+\\.(com|net|org|io|cn|ru|me|tk|xyz|top)\\b");

    // URL 正则
    private static final Pattern URL_PATTERN =
            Pattern.compile("https?://[^\\s\"'<>]+");

    // 元数据服务 IP
    private static final String METADATA_IP = "169.254.169.254";

    @Override
    public List<SecurityFindingEntity> scan(String text, String jsonPath, String phase) {
        List<SecurityFindingEntity> findings = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            return findings;
        }

        // 1. URL 扫描
        Matcher urlMatcher = URL_PATTERN.matcher(text);
        while (urlMatcher.find()) {
            String matched = urlMatcher.group();
            // 检查是否是探测类 URL
            boolean isProbe = false;
            for (String probe : PROBE_PATTERNS) {
                if (matched.contains(probe)) {
                    isProbe = true;
                    break;
                }
            }
            // 检查是否包含元数据 IP
            boolean isMetadata = matched.contains(METADATA_IP);

            String severity = isMetadata ? "critical" : (isProbe ? "high" : "low");
            String ruleId = isMetadata ? "network_metadata_service" :
                    (isProbe ? "network_probe_url" : "network_url");
            String title = isMetadata ? "Cloud Metadata Service URL" :
                    (isProbe ? "Network Probe URL" : "External URL");
            String desc = isMetadata ?
                    "Detected URL referencing cloud metadata service (169.254.169.254). This can leak instance credentials." :
                    (isProbe ?
                            "Detected URL to a network probing service that reveals public IP addresses." :
                            "Detected external URL in the content.");

            findings.add(buildFinding(ruleId, severity, title, desc, matched, jsonPath, phase));
        }

        // 2. IP 地址扫描
        Matcher ipMatcher = IP_PATTERN.matcher(text);
        while (ipMatcher.find()) {
            String matched = ipMatcher.group(1);

            // 跳过 benign IP（但元数据 IP 不跳过）
            if (BENIGN_IPS.contains(matched) && !matched.equals(METADATA_IP)) {
                continue;
            }

            if (matched.equals(METADATA_IP)) {
                findings.add(buildFinding(
                        "network_metadata_ip",
                        "critical",
                        "Cloud Metadata Service IP",
                        "Detected cloud metadata service IP (169.254.169.254). Accessing this can leak instance credentials.",
                        matched, jsonPath, phase));
            } else {
                findings.add(buildFinding(
                        "network_ip",
                        "low",
                        "IP Address",
                        "Detected IP address: " + matched,
                        matched, jsonPath, phase));
            }
        }

        // 3. 域名扫描
        Matcher domainMatcher = DOMAIN_PATTERN.matcher(text);
        while (domainMatcher.find()) {
            String matched = domainMatcher.group();

            // 检查是否是探测类域名
            boolean isProbe = false;
            for (String probe : PROBE_PATTERNS) {
                if (matched.contains(probe)) {
                    isProbe = true;
                    break;
                }
            }

            if (isProbe) {
                findings.add(buildFinding(
                        "network_probe_domain",
                        "high",
                        "Network Probe Domain",
                        "Detected domain used for network probing: " + matched,
                        matched, jsonPath, phase));
            } else {
                findings.add(buildFinding(
                        "network_domain",
                        "low",
                        "External Domain",
                        "Detected external domain: " + matched,
                        matched, jsonPath, phase));
            }
        }

        return findings;
    }

    private SecurityFindingEntity buildFinding(String ruleId, String severity, String title,
                                                String description, String evidence,
                                                String jsonPath, String phase) {
        return SecurityFindingEntity.builder()
                .id(UUID.randomUUID().toString())
                .phase(phase)
                .category(CATEGORY)
                .ruleId(ruleId)
                .severity(severity)
                .title(title)
                .description(description)
                .location(jsonPath)
                .evidenceMasked(SecurityScanner.maskEvidence(evidence))
                .evidenceHash(SecurityScanner.hashEvidence(evidence))
                .action("warn")
                .createdAt(java.time.Instant.now().toString())
                .build();
    }
}
