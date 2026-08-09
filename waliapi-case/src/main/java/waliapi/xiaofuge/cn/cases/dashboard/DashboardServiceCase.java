package waliapi.xiaofuge.cn.cases.dashboard;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import waliapi.xiaofuge.cn.api.IDashboardService;
import waliapi.xiaofuge.cn.api.dto.DashboardStatsDTO;
import waliapi.xiaofuge.cn.api.dto.RequestLogDTO;
import waliapi.xiaofuge.cn.domain.log.adapter.repository.ILogRepository;
import waliapi.xiaofuge.cn.domain.log.model.entity.LogStatsEntity;
import waliapi.xiaofuge.cn.domain.log.model.entity.RequestLogEntity;
import waliapi.xiaofuge.cn.domain.stats.adapter.repository.IStatsRepository;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 仪表盘应用服务。
 * <p>
 * 编排日志/统计仓储，完成 DTO 转换，避免 trigger 层直接依赖 domain repository。
 *
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
@Service
public class DashboardServiceCase implements IDashboardService {

    private final ILogRepository logRepository;
    private final IStatsRepository statsRepository;

    public DashboardServiceCase(ILogRepository logRepository,
                                IStatsRepository statsRepository) {
        this.logRepository = logRepository;
        this.statsRepository = statsRepository;
    }

    @Override
    public DashboardStatsDTO dashboard() {
        LogStatsEntity stats = statsRepository.getDashboardStats();
        int healthScore = calculateHealthScore(stats);
        return DashboardStatsDTO.builder()
                .totalRequests(stats.getTotalRequests())
                .totalTokens(stats.getTotalTokens())
                .totalErrors(stats.getTotalErrors())
                .avgDurationMs(stats.getAvgDurationMs())
                .activeChannels(stats.getActiveChannels())
                .activeApiKeys(stats.getActiveApiKeys())
                .healthScore(healthScore)
                .healthBadge(healthScore >= 90 ? "excellent"
                        : healthScore >= 70 ? "good"
                        : healthScore >= 50 ? "warning" : "critical")
                .build();
    }

    @Override
    public List<RequestLogDTO> logs(String apiKeyId, String channelId, String model, String riskLevel,
                                    String startTime, String endTime, String keyword,
                                    Integer page, Integer size, Integer limit) {
        if (limit != null) {
            size = limit;
            if (page == null || page == 1) {
                page = 1;
            }
        }
        if (page == null) page = 1;
        if (size == null) size = 20;
        int offset = (page - 1) * size;

        List<RequestLogEntity> logs;
        if (keyword != null && !keyword.isEmpty()) {
            logs = logRepository.searchLogs(offset, size, keyword, null, null, model, startTime, endTime, null);
        } else {
            logs = logRepository.queryLogs(offset, size, apiKeyId, channelId, model, riskLevel, startTime, endTime);
        }
        return logs.stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    public RequestLogDTO getLog(String id) {
        return toDTO(logRepository.getLogById(id));
    }

    @Override
    public boolean deleteLog(String id) {
        return logRepository.deleteLog(id);
    }

    @Override
    public boolean deleteAllLogs() {
        return logRepository.deleteAllLogs();
    }

    private RequestLogDTO toDTO(RequestLogEntity entity) {
        if (entity == null) return null;
        return RequestLogDTO.builder()
                .id(entity.getId())
                .seq(entity.getSeq())
                .apiKeyId(entity.getApiKeyId())
                .apiKeyName(entity.getApiKeyName())
                .channelId(entity.getChannelId())
                .channelName(entity.getChannelName())
                .model(entity.getModel())
                .upstreamModel(entity.getUpstreamModel())
                .mode(entity.getMode())
                .statusCode(entity.getStatusCode())
                .promptTokens(entity.getPromptTokens())
                .completionTokens(entity.getCompletionTokens())
                .totalTokens(entity.getTotalTokens())
                .durationMs(entity.getDurationMs())
                .errorMessage(entity.getErrorMessage())
                .isStream(entity.getStream())
                .isRetry(entity.getRetry())
                .riskLevel(entity.getRiskLevel())
                .riskScore(entity.getRiskScore())
                .riskSummary(entity.getRiskSummary())
                .securityAction(entity.getSecurityAction())
                .sanitized(entity.getSanitized())
                .blockedReason(entity.getBlockedReason())
                .traceId(entity.getTraceId())
                .requestBody(entity.getRequestBody())
                .responseChoices(entity.getResponseChoices())
                .createdAt(entity.getCreatedAt())
                .build();
    }

    private int calculateHealthScore(LogStatsEntity stats) {
        if (stats.getTotalRequests() == 0) return 100;
        double errorRate = (double) stats.getTotalErrors() / stats.getTotalRequests();
        int score = (int) (100 - errorRate * 100);
        if (stats.getActiveChannels() == 0) score -= 20;
        return Math.max(0, Math.min(100, score));
    }
}
