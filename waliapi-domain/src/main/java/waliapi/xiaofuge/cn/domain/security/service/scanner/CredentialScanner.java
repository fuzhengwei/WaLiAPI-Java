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
 * 凭证扫描器 — 检测 API Key、私钥、JWT、AWS、GitHub、Slack 及通用密码/令牌模式。
 */
@Component
public class CredentialScanner implements ISubScanner {

    private static final String CATEGORY = "credentials";

    // ── 规则定义 ──────────────────────────────────────────────
    private static final Rule[] RULES = {
        new Rule("credential_apikey_openai",
                "OpenAI API Key",
                "Detected OpenAI-style API key (sk-...). This key grants access to OpenAI APIs.",
                "sk-[a-zA-Z0-9]{20,}", "high"),
        new Rule("credential_apikey_generic",
                "Generic API Key",
                "Detected generic API key pattern (key-...).",
                "key-[a-zA-Z0-9]{20,}", "high"),
        new Rule("credential_apikey_google",
                "Google API Key",
                "Detected Google API key (AIza...). This key grants access to Google Cloud services.",
                "AIza[a-zA-Z0-9_-]{35}", "high"),
        new Rule("credential_private_key",
                "Private Key",
                "Detected a PEM-encoded private key. This can be used to authenticate as the key owner.",
                "-----BEGIN.*PRIVATE KEY-----", "critical"),
        new Rule("credential_private_key_rsa",
                "RSA Private Key",
                "Detected a PEM-encoded RSA private key.",
                "-----BEGIN.*RSA.*-----", "critical"),
        new Rule("credential_jwt",
                "JWT Token",
                "Detected a JSON Web Token. JWTs carry authentication claims and should not be exposed.",
                "eyJ[a-zA-Z0-9_-]+\\.eyJ[a-zA-Z0-9_-]+\\.[a-zA-Z0-9_-]+", "high"),
        new Rule("credential_aws_access",
                "AWS Access Key ID",
                "Detected AWS access key ID (AKIA...). This grants access to AWS resources.",
                "AKIA[0-9A-Z]{16}", "critical"),
        new Rule("credential_aws_secret",
                "AWS Secret Access Key",
                "Detected AWS secret access key reference. This is the secret half of AWS credentials.",
                "aws_secret_access_key", "critical"),
        new Rule("credential_github_pat",
                "GitHub Personal Access Token",
                "Detected GitHub personal access token (ghp_...). This grants access to GitHub repositories.",
                "ghp_[a-zA-Z0-9]{36}", "critical"),
        new Rule("credential_github_pat_v2",
                "GitHub Fine-grained PAT",
                "Detected GitHub fine-grained personal access token (github_pat_...).",
                "github_pat_", "critical"),
        new Rule("credential_slack_token",
                "Slack Token",
                "Detected Slack token (xox...). This grants access to Slack workspaces.",
                "xox[baprs]-[a-zA-Z0-9-]+", "high"),
        new Rule("credential_password",
                "Password Assignment",
                "Detected password assignment in plaintext. Passwords should never appear in logs or prompts.",
                "password\\s*[=:]\\s*\\S+", "high"),
        new Rule("credential_token",
                "Token Assignment",
                "Detected token assignment in plaintext. Tokens should never appear in logs or prompts.",
                "token\\s*[=:]\\s*\\S+", "high"),
        new Rule("credential_secret",
                "Secret Assignment",
                "Detected secret assignment in plaintext. Secrets should never appear in logs or prompts.",
                "secret\\s*[=:]\\s*\\S+", "high"),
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

    // ── 内部规则结构 ──────────────────────────────────────────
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
