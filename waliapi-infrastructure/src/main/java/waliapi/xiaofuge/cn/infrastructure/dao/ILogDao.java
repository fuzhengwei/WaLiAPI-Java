package waliapi.xiaofuge.cn.infrastructure.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import waliapi.xiaofuge.cn.infrastructure.dao.po.RequestLogPO;

import java.util.List;
import java.util.Map;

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
}
