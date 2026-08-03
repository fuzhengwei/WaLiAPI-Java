package waliapi.xiaofuge.cn.domain.security.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;
/**
 * @author xiaofuge bugstack.cn @小傅哥
 */

@Getter
@AllArgsConstructor
public enum RiskLevelVO {
    CLEAN("Clean", 0),
    INFO("Info", 1),
    LOW("Low", 5),
    MEDIUM("Medium", 15),
    HIGH("High", 40),
    CRITICAL("Critical", 100);

    private final String label;
    private final int threshold;

    public static RiskLevelVO fromScore(int score) {
        if (score >= 100) return CRITICAL;
        if (score >= 40) return HIGH;
        if (score >= 15) return MEDIUM;
        if (score >= 5) return LOW;
        if (score >= 1) return INFO;
        return CLEAN;
    }
}
