package waliapi.xiaofuge.cn.trigger.http.admin;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import waliapi.xiaofuge.cn.api.dto.DashboardStatsDTO;
import waliapi.xiaofuge.cn.api.dto.RequestLogDTO;
import waliapi.xiaofuge.cn.api.response.Response;
import waliapi.xiaofuge.cn.domain.log.adapter.port.ILogRepository;
import waliapi.xiaofuge.cn.domain.log.model.entity.LogStatsEntity;
import waliapi.xiaofuge.cn.domain.log.model.entity.RequestLogEntity;
import waliapi.xiaofuge.cn.domain.stats.adapter.port.IStatsRepository;

import java.util.List;
import java.util.stream.Collectors;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
@RestController
@RequestMapping("/api/v1")
public class DashboardController {

    private final ILogRepository logRepository;
    private final IStatsRepository statsRepository;

    public DashboardController(ILogRepository logRepository,
                               IStatsRepository statsRepository) {
        this.logRepository = logRepository;
        this.statsRepository = statsRepository;
    }

    @GetMapping("/dashboard")
    public Response<DashboardStatsDTO> dashboard() {
        LogStatsEntity stats = statsRepository.getDashboardStats();
        int healthScore = calculateHealthScore(stats);
        DashboardStatsDTO dto = DashboardStatsDTO.builder()
                .totalRequests(stats.getTotalRequests())
                .totalTokens(stats.getTotalTokens())
                .totalErrors(stats.getTotalErrors())
                .avgDurationMs(stats.getAvgDurationMs())
                .activeChannels(stats.getActiveChannels())
                .activeApiKeys(stats.getActiveApiKeys())
                .healthScore(healthScore)
                .healthBadge(healthScore >= 90 ? "excellent" : healthScore >= 70 ? "good" : healthScore >= 50 ? "warning" : "critical")
                .build();
        return Response.<DashboardStatsDTO>builder()
                .code("0000").info("成功")
                .data(dto)
                .build();
    }

    @GetMapping("/logs")
    public Response<List<RequestLogDTO>> logs(
            @RequestParam(required = false) String apiKeyId,
            @RequestParam(required = false) String channelId,
            @RequestParam(required = false) String model,
            @RequestParam(required = false) String riskLevel,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "20") Integer size,
            @RequestParam(required = false) Integer limit) {
        // 兼容前端 limit 参数
        if (limit != null) {
            size = limit;
            if (page == null || page == 1) {
                page = 1;
            }
        }
        int offset = (page - 1) * size;
        List<RequestLogEntity> logs;
        if (keyword != null && !keyword.isEmpty()) {
            logs = logRepository.searchLogs(offset, size, keyword, null, null, model, startTime, endTime, null);
        } else {
            logs = logRepository.queryLogs(offset, size, apiKeyId, channelId, model, riskLevel, startTime, endTime);
        }
        List<RequestLogDTO> dtos = logs.stream().map(this::toDTO).collect(Collectors.toList());
        return Response.<List<RequestLogDTO>>builder()
                .code("0000").info("成功")
                .data(dtos)
                .build();
    }

    @GetMapping("/logs/{id}")
    public Response<RequestLogDTO> getLog(@PathVariable String id) {
        RequestLogEntity log = logRepository.getLogById(id);
        return Response.<RequestLogDTO>builder()
                .code("0000").info("成功")
                .data(toDTO(log))
                .build();
    }

    @DeleteMapping("/logs/{id}")
    public Response<Boolean> deleteLog(@PathVariable String id) {
        return Response.<Boolean>builder()
                .code("0000").info("成功")
                .data(logRepository.deleteLog(id))
                .build();
    }

    @DeleteMapping("/logs")
    public Response<Boolean> deleteAllLogs() {
        return Response.<Boolean>builder()
                .code("0000").info("成功")
                .data(logRepository.deleteAllLogs())
                .build();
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
