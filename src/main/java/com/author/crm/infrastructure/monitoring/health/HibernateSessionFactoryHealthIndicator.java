package com.author.crm.infrastructure.monitoring.health;

import jakarta.persistence.metamodel.Metamodel;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

@Component
public class HibernateSessionFactoryHealthIndicator implements HealthIndicator {
    private static final String VALIDATION_QUERY = "SELECT 1";
    private static final String DETAIL_OPEN = "open";
    private static final String DETAIL_ENTITY_COUNT = "entityCount";
    private static final String DETAIL_REASON = "reason";
    private static final String REASON_SESSION_FACTORY_CLOSED = "Hibernate SessionFactory is closed";
    private static final String REASON_SESSION_FACTORY_QUERY_FAILED = "Hibernate validation query failed";
    private static final int ZERO_COUNT = 0;

    private static final Logger LOG = LoggerFactory.getLogger(HibernateSessionFactoryHealthIndicator.class);

    private final SessionFactory sessionFactory;

    public HibernateSessionFactoryHealthIndicator(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    @Override
    public @NonNull Health health() {
        if (sessionFactory.isClosed()) {
            LOG.error("Hibernate SessionFactory health check failed: SessionFactory is closed");

            return Health.down()
                    .withDetail(DETAIL_OPEN, false)
                    .withDetail(DETAIL_REASON, REASON_SESSION_FACTORY_CLOSED)
                    .build();
        }

        try (Session session = sessionFactory.openSession()) {
            session.createNativeQuery(VALIDATION_QUERY, Integer.class).getSingleResult();
            int entityCount = resolveEntityCount();

            LOG.debug("Hibernate SessionFactory health check passed ({} mapped entities)", entityCount);

            return Health.up()
                    .withDetail(DETAIL_OPEN, true)
                    .withDetail(DETAIL_ENTITY_COUNT, entityCount)
                    .build();
        } catch (RuntimeException exception) {
            LOG.error("Hibernate SessionFactory health check failed during validation query", exception);

            return Health.down(exception)
                    .withDetail(DETAIL_OPEN, !sessionFactory.isClosed())
                    .withDetail(DETAIL_REASON, REASON_SESSION_FACTORY_QUERY_FAILED)
                    .build();
        }
    }

    private int resolveEntityCount() {
        Metamodel metamodel = sessionFactory.getMetamodel();

        return metamodel != null ? metamodel.getEntities().size() : ZERO_COUNT;
    }
}
