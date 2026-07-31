package waliapi.xiaofuge.cn.domain.log.service.record;

import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;
import waliapi.xiaofuge.cn.domain.log.service.ILogService;
import waliapi.xiaofuge.cn.domain.log.adapter.port.ILogRepository;
import waliapi.xiaofuge.cn.domain.log.model.entity.LogStatsEntity;
import waliapi.xiaofuge.cn.domain.log.model.entity.RequestLogEntity;

import java.util.List;
import java.util.UUID;
/**
 * @author xiaofuge bugstack.cn @小傅哥
 */

@Slf4j
@Component
public class LogService implements ILogService {

    private final ILogRepository logRepository;

    public LogService(ILogRepository logRepository) {
        this.logRepository = logRepository;
    }

    /**
     * Record a request log
     */
    public void recordLog(RequestLogEntity logEntry) {
        if (logEntry.getId() == null || logEntry.getId().isEmpty()) {
            logEntry.setId(UUID.randomUUID().toString());
        }
        if (logEntry.getCreatedAt() == null) {
            logEntry.setCreatedAt(java.time.OffsetDateTime.now().toString());
        }
        logRepository.insertLog(logEntry);
    }

    /**
     * Get a log entry by id
     */
    public RequestLogEntity getLog(String id) {
        return logRepository.getLogById(id);
    }

    /**
     * Query logs with filters (paginated)
     */
    public List<RequestLogEntity> queryLogs(int page, int size, String apiKeyId, String channelId,
                                            String model, String riskLevel, String startTime, String endTime) {
        int offset = (page - 1) * size;
        return logRepository.queryLogs(offset, size, apiKeyId, channelId, model, riskLevel, startTime, endTime);
    }

    /**
     * Count logs with filters
     */
    public int countLogs(String apiKeyId, String channelId, String model, String riskLevel,
                         String startTime, String endTime) {
        return logRepository.countLogs(apiKeyId, channelId, model, riskLevel, startTime, endTime);
    }

    /**
     * Get log statistics
     */
    public LogStatsEntity getLogStats() {
        return logRepository.getLogStats();
    }

    /**
     * Get dashboard statistics
     */
    public LogStatsEntity getDashboardStats() {
        return logRepository.getDashboardStats();
    }
}
