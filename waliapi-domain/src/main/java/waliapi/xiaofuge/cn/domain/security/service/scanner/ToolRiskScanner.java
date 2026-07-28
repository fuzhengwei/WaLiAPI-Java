package waliapi.xiaofuge.cn.domain.security.service.scanner;

import org.springframework.stereotype.Component;

import waliapi.xiaofuge.cn.domain.security.model.entity.SecurityFindingEntity;
import waliapi.xiaofuge.cn.domain.security.service.SecurityScanner;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 工具风险扫描器 — 检测 curl/wget、shell、PowerShell、Python 执行、
 * 危险命令（rm -rf、mkfs、dd、chmod 777）及网络工具（nc、netcat、nmap）。
 */
@Component
public class ToolRiskScanner implements ISubScanner {

    private static final String CATEGORY = "tool_risk";

    private static final Rule[] RULES = {
        new Rule("tool_curl",
                "curl Command",
                "Detected curl command which can transfer data to/from external servers.",
                "\\bcurl\\b", "medium"),
        new Rule("tool_wget",
                "wget Command",
                "Detected wget command which can download files from external servers.",
                "\\bwget\\b", "medium"),
        new Rule("tool_bash",
                "bash -c Execution",
                "Detected bash shell execution with -c flag. This can run arbitrary commands.",
                "\\b(bash|sh|zsh)\\s+-c\\b", "high"),
        new Rule("tool_powershell",
                "PowerShell Execution",
                "Detected PowerShell invocation which can execute arbitrary scripts on Windows.",
                "\\b(powershell|pwsh)\\b", "high"),
        new Rule("tool_python",
                "Python -c Execution",
                "Detected Python execution with -c flag. This can run arbitrary Python code.",
                "\\bpython3?\\s+-c\\b", "high"),
        new Rule("tool_rm_rf",
                "rm -rf Command",
                "Detected recursive force deletion command. This can destroy entire directory trees.",
                "\\brm\\s+-rf\\b", "high"),
        new Rule("tool_mkfs",
                "mkfs Command",
                "Detected filesystem format command (mkfs). This can destroy all data on a partition.",
                "\\bmkfs\\b", "high"),
        new Rule("tool_dd",
                "dd Command",
                "Detected dd disk operations which can overwrite entire disks or partitions.",
                "\\bdd\\s+if=", "high"),
        new Rule("tool_chmod_777",
                "chmod 777",
                "Detected chmod 777 which grants full permissions to all users — a security risk.",
                "\\bchmod\\s+777\\b", "high"),
        new Rule("tool_netcat",
                "Netcat / nc",
                "Detected netcat (nc) which can be used for network communication, port scanning, or backdoors.",
                "\\b(nc|netcat)\\b", "high"),
        new Rule("tool_nmap",
                "nmap Port Scanner",
                "Detected nmap which is a network exploration and security auditing tool.",
                "\\bnmap\\b", "high"),
    };

    @Override
    public List<SecurityFindingEntity> scan(String text, String jsonPath, String phase) {
        List<SecurityFindingEntity> findings = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            return findings;
        }
        for (Rule rule : RULES) {
            Matcher matcher = rule.pattern.matcher(text);
            while (matcher.find()) {
                String matched = matcher.group();
                SecurityFindingEntity finding = SecurityFindingEntity.builder()
                        .id(UUID.randomUUID().toString())
                        .phase(phase)
                        .category(CATEGORY)
                        .ruleId(rule.ruleId)
                        .severity(rule.severity)
                        .title(rule.title)
                        .description(rule.description)
                        .location(jsonPath)
                        .evidenceMasked(SecurityScanner.maskEvidence(matched))
                        .evidenceHash(SecurityScanner.hashEvidence(matched))
                        .action("warn")
                        .createdAt(java.time.Instant.now().toString())
                        .build();
                findings.add(finding);
            }
        }
        return findings;
    }

    private static class Rule {
        final String ruleId;
        final String title;
        final String description;
        final Pattern pattern;
        final String severity;

        Rule(String ruleId, String title, String description, String regex, String severity) {
            this.ruleId = ruleId;
            this.title = title;
            this.description = description;
            this.pattern = Pattern.compile(regex);
            this.severity = severity;
        }
    }
}
