package waliapi.xiaofuge.cn.domain.security.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;
/**
 * @author xiaofuge bugstack.cn @小傅哥
 */

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SecurityScanResultEntity {
    private String riskLevel;     // "Clean", "Info", "Low", "Medium", "High", "Critical"
    private int riskScore;
    private String summary;
    private List<SecurityFindingEntity> findings;
    private boolean blocked;
    private String blockedReason;
    private boolean sanitized;
}
