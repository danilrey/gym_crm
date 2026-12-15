package com.author.crm.infrastructure.monitoring.health;

import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;

@Component
public class HikariPoolHealthIndicator implements HealthIndicator {
    private static final Logger LOG = LoggerFactory.getLogger(HikariPoolHealthIndicator.class);
    private static final String DETAIL_POOL_NAME = "poolName";
    private static final String DETAIL_ACTIVE_CONNECTIONS = "activeConnections";
    private static final String DETAIL_IDLE_CONNECTIONS = "idleConnections";
    private static final String DETAIL_TOTAL_CONNECTIONS = "totalConnections";
    private static final String DETAIL_MAX_POOL_SIZE = "maxPoolSize";
    private static final String DETAIL_THREADS_AWAITING = "threadsAwaitingConnection";
    private static final String DETAIL_REASON = "reason";
    private static final String REASON_POOL_CLOSED = "HikariCP DataSource is closed";
    private static final String REASON_POOL_UNAVAILABLE = "HikariCP pool metrics are not yet initialized";
    private static final String REASON_POOL_EXHAUSTED = "HikariCP connection pool is exhausted";
    private static final String REASON_UNSUPPORTED_DATASOURCE = "Configured DataSource is not a HikariDataSource";

    private final DataSource dataSource;

    public HikariPoolHealthIndicator(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public @NonNull Health health() {
        if (!(dataSource instanceof HikariDataSource hikariDataSource)) {
            LOG.debug("Skipping HikariCP health details: DataSource is not a HikariDataSource");

            return Health.unknown()
                    .withDetail(DETAIL_REASON, REASON_UNSUPPORTED_DATASOURCE)
                    .build();
        }

        String poolName = hikariDataSource.getPoolName();
        int maxPoolSize = hikariDataSource.getMaximumPoolSize();

        if (hikariDataSource.isClosed()) {
            LOG.error("HikariCP health check failed: pool {} is closed", poolName);

            return Health.down()
                    .withDetail(DETAIL_POOL_NAME, poolName)
                    .withDetail(DETAIL_REASON, REASON_POOL_CLOSED)
                    .build();
        }

        HikariPoolMXBean poolMXBean = hikariDataSource.getHikariPoolMXBean();
        if (poolMXBean == null) {
            LOG.debug("HikariCP pool {} is open but metrics bean is not yet initialized", poolName);

            return Health.up()
                    .withDetail(DETAIL_POOL_NAME, poolName)
                    .withDetail(DETAIL_MAX_POOL_SIZE, maxPoolSize)
                    .withDetail(DETAIL_REASON, REASON_POOL_UNAVAILABLE)
                    .build();
        }

        int active = poolMXBean.getActiveConnections();
        int idle = poolMXBean.getIdleConnections();
        int total = poolMXBean.getTotalConnections();
        int awaiting = poolMXBean.getThreadsAwaitingConnection();

        Health.Builder builder = (active >= maxPoolSize && awaiting > 0)
                ? exhaustedBuilder(poolName, active, maxPoolSize, awaiting)
                : healthyBuilder(poolName, active, maxPoolSize);

        return builder
                .withDetail(DETAIL_POOL_NAME, poolName)
                .withDetail(DETAIL_ACTIVE_CONNECTIONS, active)
                .withDetail(DETAIL_IDLE_CONNECTIONS, idle)
                .withDetail(DETAIL_TOTAL_CONNECTIONS, total)
                .withDetail(DETAIL_MAX_POOL_SIZE, maxPoolSize)
                .withDetail(DETAIL_THREADS_AWAITING, awaiting)
                .build();
    }

    private Health.Builder exhaustedBuilder(String poolName, int active, int maxPoolSize, int awaiting) {
        LOG.warn("HikariCP pool {} is exhausted: active={}/{}, awaiting={}", poolName, active, maxPoolSize, awaiting);

        return Health.down().withDetail(DETAIL_REASON, REASON_POOL_EXHAUSTED);
    }

    private Health.Builder healthyBuilder(String poolName, int active, int maxPoolSize) {
        LOG.debug("HikariCP pool {} health check passed: active={}/{}", poolName, active, maxPoolSize);

        return Health.up();
    }
}
