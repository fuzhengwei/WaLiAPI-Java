package waliapi.xiaofuge.cn.domain.security.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import waliapi.xiaofuge.cn.domain.security.model.valobj.RiskLevelVO;
import java.util.List;
/**
 * @author xiaofuge bugstack.cn @小傅哥
 */

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SecurityScanResultEntity {
    private RiskLevelVO riskLevel;  // 风险等级（值对象）
    private int riskScore;
    private String summary;
    private List<SecurityFindingEntity> findings;
    private boolean blocked;
    private String blockedReason;
    private boolean sanitized;
}
