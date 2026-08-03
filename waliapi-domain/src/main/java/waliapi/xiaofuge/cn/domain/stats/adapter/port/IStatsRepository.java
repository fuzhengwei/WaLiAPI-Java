package waliapi.xiaofuge.cn.domain.stats.adapter.port;

import waliapi.xiaofuge.cn.domain.log.model.entity.LogStatsEntity;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
public interface IStatsRepository {
    LogStatsEntity getDashboardStats();
}
