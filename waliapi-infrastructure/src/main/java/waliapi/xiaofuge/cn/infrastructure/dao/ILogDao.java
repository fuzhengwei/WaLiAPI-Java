package waliapi.xiaofuge.cn.infrastructure.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import waliapi.xiaofuge.cn.infrastructure.dao.po.RequestLogPO;

import java.util.List;
import java.util.Map;
/**
 * @author xiaofuge bugstack.cn @小傅哥
 */

@Mapper
public interface ILogDao {
    int insertLog(RequestLogPO log);

    RequestLogPO getLogById(@Param("id") String id);

    List<RequestLogPO> queryLogs(@Param("offset") int offset,
                                 @Param("limit") int limit,
                                 @Param("apiKeyId") String apiKeyId,
                                 @Param("channelId") String channelId,
                                 @Param("model") String model,
                                 @Param("riskLevel") String riskLevel,
                                 @Param("startTime") String startTime,
                                 @Param("endTime") String endTime);

    int countLogs(@Param("apiKeyId") String apiKeyId,
                  @Param("channelId") String channelId,
                  @Param("model") String model,
                  @Param("riskLevel") String riskLevel,
                  @Param("startTime") String startTime,
                  @Param("endTime") String endTime);

    Map<String, Object> getLogStats();

    Map<String, Object> getDashboardStats();

    /** 高级日志搜索 */
    List<RequestLogPO> searchLogs(@Param("offset") int offset,
                                  @Param("limit") int limit,
                                  @Param("keyword") String keyword,
                                  @Param("apiKeyName") String apiKeyName,
                                  @Param("channelName") String channelName,
                                  @Param("model") String model,
                                  @Param("dateFrom") String dateFrom,
                                  @Param("dateTo") String dateTo,
                                  @Param("traceId") String traceId);

    /** 高级日志搜索计数 */
    int countSearchLogs(@Param("keyword") String keyword,
                        @Param("apiKeyName") String apiKeyName,
                        @Param("channelName") String channelName,
                        @Param("model") String model,
                        @Param("dateFrom") String dateFrom,
                        @Param("dateTo") String dateTo,
                        @Param("traceId") String traceId);

    /** 删除单条日志 */
    int deleteLog(@Param("id") String id);

    /** 清空所有日志 */
    int deleteAllLogs();
}
