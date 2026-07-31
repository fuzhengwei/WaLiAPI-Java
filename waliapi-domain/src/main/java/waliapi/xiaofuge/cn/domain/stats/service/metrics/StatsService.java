package waliapi.xiaofuge.cn.domain.stats.service.metrics;

import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;
import waliapi.xiaofuge.cn.domain.log.model.entity.LogStatsEntity;
import waliapi.xiaofuge.cn.domain.stats.service.IStatsService;
import waliapi.xiaofuge.cn.domain.stats.adapter.port.IStatsRepository;
import waliapi.xiaofuge.cn.domain.stats.model.valobj.DashboardStatsVO;
/**
 * @author xiaofuge bugstack.cn @小傅哥
 */

@Slf4j
@Component
public class StatsService implements IStatsService {

    private final IStatsRepository statsRepository;

    public StatsService(IStatsRepository statsRepository) {
        this.statsRepository = statsRepository;
    }

    /**
     * Get dashboard statistics with health score calculation
     *
     * Health score logic:
     *   - score = 100
     *   - errorRate > 5%  → score -= 30
     *   - errorRate > 20% → score = 40
     *   - avgDurationMs > 5000 → score -= 20
     *   - activeChannels == 0 → score = 0
     *   - badge: >=90 "healthy", >=70 "warning", otherwise "critical"
     */
    public DashboardStatsVO getDashboardStats() {
        LogStatsEntity stats = statsRepository.getDashboardStats();
        if (stats == null) {
            return DashboardStatsVO.builder()
                    .healthScore(0)
                    .healthBadge("critical")
                    .build();
        }

        int score = 100;
        long totalRequests = stats.getTotalRequests();
        long totalErrors = stats.getTotalErrors();

        // Calculate error rate
        double errorRate = totalRequests > 0 ? (double) totalErrors / totalRequests * 100 : 0;

        // Apply scoring rules
        if (stats.getActiveChannels() == 0) {
            score = 0;
        } else {
            if (errorRate > 20) {
                score = 40;
            } else if (errorRate > 5) {
                score -= 30;
            }
            if (stats.getAvgDurationMs() > 5000) {
                score -= 20;
            }
        }

        // Clamp score
        score = Math.max(0, Math.min(100, score));

        // Determine badge
        String badge;
        if (score >= 90) {
            badge = "healthy";
        } else if (score >= 70) {
            badge = "warning";
        } else {
            badge = "critical";
        }

        return DashboardStatsVO.builder()
                .totalRequests(totalRequests)
                .totalTokens(stats.getTotalTokens())
                .totalErrors(totalErrors)
                .avgDurationMs(stats.getAvgDurationMs())
                .activeChannels(stats.getActiveChannels())
                .activeApiKeys(stats.getActiveApiKeys())
                .healthScore(score)
                .healthBadge(badge)
                .build();
    }
}
