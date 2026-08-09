package waliapi.xiaofuge.cn.infrastructure.adapter.repository;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import waliapi.xiaofuge.cn.domain.log.model.entity.LogStatsEntity;
import waliapi.xiaofuge.cn.domain.stats.adapter.repository.IStatsRepository;
import waliapi.xiaofuge.cn.infrastructure.dao.ILogDao;

import java.util.Map;
/**
 * @author xiaofuge bugstack.cn @小傅哥
 */

@Slf4j
@Repository
public class StatsRepository implements IStatsRepository {

    private final ILogDao logDao;

    public StatsRepository(ILogDao logDao) {
        this.logDao = logDao;
    }

    @Override
    public LogStatsEntity getDashboardStats() {
        Map<String, Object> stats = logDao.getDashboardStats();
        if (stats == null) {
            return LogStatsEntity.builder()
                    .totalRequests(0)
                    .totalTokens(0)
                    .totalErrors(0)
                    .avgDurationMs(0)
                    .activeChannels(0)
                    .activeApiKeys(0)
                    .build();
        }
        return LogStatsEntity.builder()
                .totalRequests(toLong(stats.get("totalRequests")))
                .totalTokens(toLong(stats.get("totalTokens")))
                .totalErrors(toLong(stats.get("totalErrors")))
                .avgDurationMs(toDouble(stats.get("avgDurationMs")))
                .activeChannels(toInt(stats.get("activeChannels")))
                .activeApiKeys(toInt(stats.get("activeApiKeys")))
                .build();
    }

    private long toLong(Object val) {
        if (val == null) return 0;
        if (val instanceof Number) return ((Number) val).longValue();
        return Long.parseLong(val.toString());
    }

    private int toInt(Object val) {
        if (val == null) return 0;
        if (val instanceof Number) return ((Number) val).intValue();
        return Integer.parseInt(val.toString());
    }

    private double toDouble(Object val) {
        if (val == null) return 0;
        if (val instanceof Number) return ((Number) val).doubleValue();
        return Double.parseDouble(val.toString());
    }
}
