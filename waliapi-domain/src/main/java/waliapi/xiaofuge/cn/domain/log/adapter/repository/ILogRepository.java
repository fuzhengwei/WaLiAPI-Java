package waliapi.xiaofuge.cn.domain.log.adapter.repository;

import waliapi.xiaofuge.cn.domain.log.model.entity.LogStatsEntity;
import waliapi.xiaofuge.cn.domain.log.model.entity.RequestLogEntity;

import java.util.List;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
public interface ILogRepository {
    void insertLog(RequestLogEntity log);

    RequestLogEntity getLogById(String id);

    List<RequestLogEntity> queryLogs(int offset, int limit, String apiKeyId, String channelId,
                                     String model, String riskLevel, String startTime, String endTime);

    int countLogs(String apiKeyId, String channelId, String model, String riskLevel,
                  String startTime, String endTime);

    LogStatsEntity getLogStats();

    LogStatsEntity getDashboardStats();

    // ==================== Extended Query ====================

    /** 高级日志搜索（支持 keyword/apiKeyName/channelName/traceId 等额外过滤） */
    List<RequestLogEntity> searchLogs(int offset, int limit, String keyword, String apiKeyName,
                                      String channelName, String model, String dateFrom, String dateTo,
                                      String traceId);

    /** 高级日志搜索计数 */
    int countSearchLogs(String keyword, String apiKeyName, String channelName, String model,
                        String dateFrom, String dateTo, String traceId);

    /** 删除单条日志 */
    boolean deleteLog(String id);

    /** 清空所有日志 */
    boolean deleteAllLogs();
}
