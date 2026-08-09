package waliapi.xiaofuge.cn.infrastructure.adapter.repository;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import waliapi.xiaofuge.cn.domain.log.adapter.repository.ILogRepository;
import waliapi.xiaofuge.cn.domain.log.model.entity.LogStatsEntity;
import waliapi.xiaofuge.cn.domain.log.model.entity.RequestLogEntity;
import waliapi.xiaofuge.cn.infrastructure.dao.ILogDao;
import waliapi.xiaofuge.cn.infrastructure.dao.po.RequestLogPO;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
/**
 * @author xiaofuge bugstack.cn @小傅哥
 */

@Slf4j
@Repository
public class LogRepository implements ILogRepository {

    private final ILogDao logDao;

    public LogRepository(ILogDao logDao) {
        this.logDao = logDao;
    }

    @Override
    public void insertLog(RequestLogEntity log) {
        RequestLogPO po = toPO(log);
        logDao.insertLog(po);
    }

    @Override
    public RequestLogEntity getLogById(String id) {
        RequestLogPO po = logDao.getLogById(id);
        return po != null ? toEntity(po) : null;
    }

    @Override
    public List<RequestLogEntity> queryLogs(int offset, int limit, String apiKeyId, String channelId,
                                            String model, String riskLevel, String startTime, String endTime) {
        return logDao.queryLogs(offset, limit, apiKeyId, channelId, model, riskLevel, startTime, endTime)
                .stream().map(this::toEntity).collect(Collectors.toList());
    }

    @Override
    public int countLogs(String apiKeyId, String channelId, String model, String riskLevel,
                         String startTime, String endTime) {
        return logDao.countLogs(apiKeyId, channelId, model, riskLevel, startTime, endTime);
    }

    @Override
    public LogStatsEntity getLogStats() {
        Map<String, Object> stats = logDao.getLogStats();
        return mapToStats(stats);
    }

    @Override
    public LogStatsEntity getDashboardStats() {
        Map<String, Object> stats = logDao.getDashboardStats();
        return mapToStats(stats);
    }

    @Override
    public boolean deleteLog(String id) {
        return logDao.deleteLog(id) > 0;
    }

    @Override
    public boolean deleteAllLogs() {
        return logDao.deleteAllLogs() > 0;
    }

    // ==================== Extended Query ====================

    @Override
    public List<RequestLogEntity> searchLogs(int offset, int limit, String keyword, String apiKeyName,
                                             String channelName, String model, String dateFrom, String dateTo,
                                             String traceId) {
        return logDao.searchLogs(offset, limit, keyword, apiKeyName, channelName, model, dateFrom, dateTo, traceId)
                .stream().map(this::toEntity).collect(Collectors.toList());
    }

    @Override
    public int countSearchLogs(String keyword, String apiKeyName, String channelName, String model,
                               String dateFrom, String dateTo, String traceId) {
        return logDao.countSearchLogs(keyword, apiKeyName, channelName, model, dateFrom, dateTo, traceId);
    }

    // ==================== Conversion ====================

    private RequestLogPO toPO(RequestLogEntity entity) {
        RequestLogPO po = new RequestLogPO();
        po.setId(entity.getId());
        po.setSeq(entity.getSeq());
        po.setApiKeyId(entity.getApiKeyId());
        po.setApiKeyName(entity.getApiKeyName());
        po.setChannelId(entity.getChannelId());
        po.setChannelName(entity.getChannelName());
        po.setModel(entity.getModel());
        po.setUpstreamModel(entity.getUpstreamModel());
        po.setMode(entity.getMode());
        po.setProtocolType(entity.getProtocolType());
        po.setStream(entity.getStream());
        po.setRetry(entity.getRetry());
        po.setStatusCode(entity.getStatusCode());
        po.setPromptTokens(entity.getPromptTokens());
        po.setCompletionTokens(entity.getCompletionTokens());
        po.setTotalTokens(entity.getTotalTokens());
        po.setDurationMs(entity.getDurationMs());
        po.setRiskLevel(entity.getRiskLevel());
        po.setRiskScore(entity.getRiskScore());
        po.setRiskSummary(entity.getRiskSummary());
        po.setSecurityAction(entity.getSecurityAction());
        po.setSanitized(entity.getSanitized());
        po.setBlockedReason(entity.getBlockedReason());
        po.setClientIp(entity.getClientIp());
        po.setErrorMessage(entity.getErrorMessage());
        po.setRequestBody(entity.getRequestBody());
        po.setResponseChoices(entity.getResponseChoices());
        po.setTraceId(entity.getTraceId());
        po.setCreatedAt(entity.getCreatedAt());
        return po;
    }

    private RequestLogEntity toEntity(RequestLogPO po) {
        return RequestLogEntity.builder()
                .id(po.getId())
                .seq(po.getSeq())
                .apiKeyId(po.getApiKeyId())
                .apiKeyName(po.getApiKeyName())
                .channelId(po.getChannelId())
                .channelName(po.getChannelName())
                .model(po.getModel())
                .upstreamModel(po.getUpstreamModel())
                .mode(po.getMode())
                .protocolType(po.getProtocolType())
                .stream(po.getStream())
                .retry(po.getRetry())
                .statusCode(po.getStatusCode())
                .promptTokens(po.getPromptTokens())
                .completionTokens(po.getCompletionTokens())
                .totalTokens(po.getTotalTokens())
                .durationMs(po.getDurationMs())
                .riskLevel(po.getRiskLevel())
                .riskScore(po.getRiskScore())
                .riskSummary(po.getRiskSummary())
                .securityAction(po.getSecurityAction())
                .sanitized(po.getSanitized())
                .blockedReason(po.getBlockedReason())
                .clientIp(po.getClientIp())
                .errorMessage(po.getErrorMessage())
                .requestBody(po.getRequestBody())
                .responseChoices(po.getResponseChoices())
                .traceId(po.getTraceId())
                .createdAt(po.getCreatedAt())
                .build();
    }

    private LogStatsEntity mapToStats(Map<String, Object> map) {
        if (map == null) {
            return LogStatsEntity.builder()
                    .totalRequests(0)
                    .totalTokens(0)
                    .totalErrors(0)
                    .avgDurationMs(0)
                    .activeChannels(0)
                    .activeApiKeys(0)
                    .build();
        }
        return LogStatsEntity.builder()
                .totalRequests(toLong(map.get("totalRequests")))
                .totalTokens(toLong(map.get("totalTokens")))
                .totalErrors(toLong(map.get("totalErrors")))
                .avgDurationMs(toDouble(map.get("avgDurationMs")))
                .activeChannels(toInt(map.get("activeChannels")))
                .activeApiKeys(toInt(map.get("activeApiKeys")))
                .build();
    }

    private long toLong(Object val) {
        if (val == null) return 0;
        if (val instanceof Number) return ((Number) val).longValue();
        return Long.parseLong(val.toString());
    }

    private int toInt(Object val) {
        if (val == null) return 0;
        if (val instanceof Number) return ((Number) val).intValue();
        return Integer.parseInt(val.toString());
    }

    private double toDouble(Object val) {
        if (val == null) return 0;
        if (val instanceof Number) return ((Number) val).doubleValue();
        return Double.parseDouble(val.toString());
    }
}
