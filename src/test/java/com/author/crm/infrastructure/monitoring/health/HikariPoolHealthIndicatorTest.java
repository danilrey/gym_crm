package com.author.crm.infrastructure.monitoring.health;

import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.Status;

import javax.sql.DataSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HikariPoolHealthIndicatorTest {
    private static final String POOL_NAME = "GymCrmTestPool";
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
    private static final int ZERO_COUNT = 0;
    private static final int MAX_POOL_SIZE = 10;
    private static final int ACTIVE_HEALTHY = 3;
    private static final int IDLE_HEALTHY = 7;
    private static final int TOTAL_CONNECTIONS = 10;
    private static final int AWAITING_NONE = 0;
    private static final int AWAITING_THREADS = 2;

    @Mock
    private HikariDataSource hikariDataSource;
    @Mock
    private HikariPoolMXBean poolMXBean;

    @Test
    void reportsUnknownWhenDataSourceIsNotHikari() {
        DataSource otherDataSource = mock(DataSource.class);

        HikariPoolHealthIndicator indicator = new HikariPoolHealthIndicator(otherDataSource);
        Health health = indicator.health();

        assertEquals(Status.UNKNOWN, health.getStatus());
        assertEquals(REASON_UNSUPPORTED_DATASOURCE, health.getDetails().get(DETAIL_REASON));
    }

    @Test
    void reportsDownWhenPoolIsClosed() {
        mockDefaults();
        when(hikariDataSource.isClosed()).thenReturn(true);

        HikariPoolHealthIndicator indicator = new HikariPoolHealthIndicator(hikariDataSource);
        Health health = indicator.health();

        assertEquals(Status.DOWN, health.getStatus());
        assertEquals(POOL_NAME, health.getDetails().get(DETAIL_POOL_NAME));
        assertEquals(REASON_POOL_CLOSED, health.getDetails().get(DETAIL_REASON));
    }

    @Test
    void reportsUpWhenPoolMetricsBeanIsNotYetInitialized() {
        mockDefaults();
        when(hikariDataSource.isClosed()).thenReturn(false);
        when(hikariDataSource.getHikariPoolMXBean()).thenReturn(null);

        HikariPoolHealthIndicator indicator = new HikariPoolHealthIndicator(hikariDataSource);
        Health health = indicator.health();

        assertEquals(Status.UP, health.getStatus());
        assertEquals(REASON_POOL_UNAVAILABLE, health.getDetails().get(DETAIL_REASON));
    }

    @Test
    void reportsUpWhenPoolHasAvailableCapacity() {
        stubOpenPool(ACTIVE_HEALTHY, IDLE_HEALTHY, AWAITING_NONE);

        HikariPoolHealthIndicator indicator = new HikariPoolHealthIndicator(hikariDataSource);
        Health health = indicator.health();

        assertEquals(Status.UP, health.getStatus());
        assertEquals(POOL_NAME, health.getDetails().get(DETAIL_POOL_NAME));
        assertEquals(ACTIVE_HEALTHY, health.getDetails().get(DETAIL_ACTIVE_CONNECTIONS));
        assertEquals(IDLE_HEALTHY, health.getDetails().get(DETAIL_IDLE_CONNECTIONS));
        assertEquals(TOTAL_CONNECTIONS, health.getDetails().get(DETAIL_TOTAL_CONNECTIONS));
        assertEquals(MAX_POOL_SIZE, health.getDetails().get(DETAIL_MAX_POOL_SIZE));
        assertEquals(AWAITING_NONE, health.getDetails().get(DETAIL_THREADS_AWAITING));
    }

    @Test
    void reportsDownWhenPoolIsExhaustedWithWaitingThreads() {
        stubOpenPool(MAX_POOL_SIZE, ZERO_COUNT, AWAITING_THREADS);

        HikariPoolHealthIndicator indicator = new HikariPoolHealthIndicator(hikariDataSource);
        Health health = indicator.health();

        assertEquals(Status.DOWN, health.getStatus());
        assertEquals(REASON_POOL_EXHAUSTED, health.getDetails().get(DETAIL_REASON));
        assertEquals(AWAITING_THREADS, health.getDetails().get(DETAIL_THREADS_AWAITING));
    }

    private void stubOpenPool(int active, int idle, int awaiting) {
        mockDefaults();
        when(hikariDataSource.isClosed()).thenReturn(false);
        when(hikariDataSource.getHikariPoolMXBean()).thenReturn(poolMXBean);
        when(poolMXBean.getActiveConnections()).thenReturn(active);
        when(poolMXBean.getIdleConnections()).thenReturn(idle);
        when(poolMXBean.getTotalConnections()).thenReturn(HikariPoolHealthIndicatorTest.TOTAL_CONNECTIONS);
        when(poolMXBean.getThreadsAwaitingConnection()).thenReturn(awaiting);
    }

    private void mockDefaults() {
        when(hikariDataSource.getPoolName()).thenReturn(POOL_NAME);
        when(hikariDataSource.getMaximumPoolSize()).thenReturn(MAX_POOL_SIZE);
    }
}
