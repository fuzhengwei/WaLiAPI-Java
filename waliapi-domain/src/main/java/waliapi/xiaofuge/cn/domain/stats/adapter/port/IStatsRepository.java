package waliapi.xiaofuge.cn.domain.stats.adapter.port;

import waliapi.xiaofuge.cn.domain.log.model.entity.LogStatsEntity;

public interface IStatsRepository {
    LogStatsEntity getDashboardStats();
}
