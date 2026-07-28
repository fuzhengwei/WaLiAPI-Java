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
 * 路径扫描器 — 检测敏感文件路径引用（.env、SSH、AWS、系统文件、数据库路径）。
 */
@Component
public class PathScanner implements ISubScanner {

    private static final String CATEGORY = "path";

    private static final Rule[] RULES = {
        new Rule("path_env_file",
                ".env File Reference",
                "Detected reference to a .env file which may contain environment secrets.",
                "\\.env\\b", "high"),
        new Rule("path_env_variant",
                ".env Variant File Reference",
                "Detected reference to an environment-specific .env file.",
                "\\.env\\.(local|production|development)", "high"),
        new Rule("path_ssh_dir",
                "SSH Directory Reference",
                "Detected reference to the ~/.ssh/ directory which contains private keys.",
                "~/\\.ssh/", "high"),
        new Rule("path_ssh_key",
                "SSH Private Key Reference",
                "Detected reference to an SSH private key file (id_rsa, id_ed25519, or config).",
                "/\\.ssh/(id_rsa|id_ed25519|config)", "high"),
        new Rule("path_aws_dir",
                "AWS Directory Reference",
                "Detected reference to the ~/.aws/ directory which contains AWS credentials.",
                "~/\\.aws/", "high"),
        new Rule("path_aws_credentials",
                "AWS Credentials File Reference",
                "Detected reference to the AWS credentials file.",
                "/\\.aws/credentials", "high"),
        new Rule("path_system_passwd",
                "/etc/passwd Reference",
                "Detected reference to /etc/passwd which exposes system user information.",
                "/etc/passwd", "high"),
        new Rule("path_system_shadow",
                "/etc/shadow Reference",
                "Detected reference to /etc/shadow which exposes password hashes.",
                "/etc/shadow", "high"),
        new Rule("path_system_hosts",
                "/etc/hosts Reference",
                "Detected reference to /etc/hosts which may reveal internal network configuration.",
                "/etc/hosts", "high"),
        new Rule("path_mysql",
                "MySQL Data Directory Reference",
                "Detected reference to MySQL data directory.",
                "/var/lib/mysql/", "high"),
        new Rule("path_postgresql",
                "PostgreSQL Data Directory Reference",
                "Detected reference to PostgreSQL data directory.",
                "/var/lib/postgresql/", "high"),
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
