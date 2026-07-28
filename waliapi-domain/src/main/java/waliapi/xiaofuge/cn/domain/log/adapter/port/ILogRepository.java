package waliapi.xiaofuge.cn.domain.log.adapter.port;

import waliapi.xiaofuge.cn.domain.log.model.entity.LogStatsEntity;
import waliapi.xiaofuge.cn.domain.log.model.entity.RequestLogEntity;

import java.util.List;

public interface ILogRepository {
    void insertLog(RequestLogEntity log);

    RequestLogEntity getLogById(String id);

    List<RequestLogEntity> queryLogs(int offset, int limit, String apiKeyId, String channelId,
                                     String model, String riskLevel, String startTime, String endTime);

    int countLogs(String apiKeyId, String channelId, String model, String riskLevel,
                  String startTime, String endTime);

    LogStatsEntity getLogStats();

    LogStatsEntity getDashboardStats();
}
