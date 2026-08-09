package waliapi.xiaofuge.cn.domain.stats.adapter.repository;

import waliapi.xiaofuge.cn.domain.log.model.entity.LogStatsEntity;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
public interface IStatsRepository {
    LogStatsEntity getDashboardStats();
}
