package waliapi.xiaofuge.cn.api;

import waliapi.xiaofuge.cn.api.dto.DashboardStatsDTO;
import waliapi.xiaofuge.cn.api.dto.RequestLogDTO;

import java.util.List;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
public interface IDashboardService {

    /** 仪表盘汇总统计 */
    DashboardStatsDTO dashboard();

    /** 分页查询日志（支持关键词检索） */
    List<RequestLogDTO> logs(String apiKeyId, String channelId, String model, String riskLevel,
                             String startTime, String endTime, String keyword,
                             Integer page, Integer size, Integer limit);

    /** 查询单条日志 */
    RequestLogDTO getLog(String id);

    /** 删除单条日志 */
    boolean deleteLog(String id);

    /** 清空全部日志 */
    boolean deleteAllLogs();
}
