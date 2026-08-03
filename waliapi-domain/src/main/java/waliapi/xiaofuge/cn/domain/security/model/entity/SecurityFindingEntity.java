package waliapi.xiaofuge.cn.domain.security.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
/**
 * @author xiaofuge bugstack.cn @小傅哥
 */

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SecurityFindingEntity {
    private String id;
    private String logId;
    private String phase;         // "request" or "response"
    private String category;      // "credentials", "path", "unicode", "network", "tool_risk", "tracking", "fingerprint"
    private String ruleId;
    private String severity;      // "info", "low", "medium", "high", "critical"
    private String title;
    private String description;
    private String location;      // JSON path like "$.messages[0].content"
    private String evidenceMasked;
    private String evidenceHash;
    private String action;        // "allow", "warn", "redact", "block"
    private String createdAt;
}
