package waliapi.xiaofuge.cn.domain.log.service;

import waliapi.xiaofuge.cn.domain.log.model.entity.LogStatsEntity;
import waliapi.xiaofuge.cn.domain.log.model.entity.RequestLogEntity;

import java.util.List;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
public interface ILogService {
    void recordLog(RequestLogEntity logEntry);
    RequestLogEntity getLog(String id);
    List<RequestLogEntity> queryLogs(int page, int size, String apiKeyId, String channelId,
                                      String model, String riskLevel, String startTime, String endTime);
    int countLogs(String apiKeyId, String channelId, String model, String riskLevel,
                  String startTime, String endTime);
    LogStatsEntity getLogStats();
    LogStatsEntity getDashboardStats();
}
