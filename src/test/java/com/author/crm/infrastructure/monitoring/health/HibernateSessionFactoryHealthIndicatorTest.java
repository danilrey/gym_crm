package com.author.crm.infrastructure.monitoring.health;

import jakarta.persistence.metamodel.EntityType;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.metamodel.MappingMetamodel;
import org.hibernate.query.NativeQuery;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.Status;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HibernateSessionFactoryHealthIndicatorTest {
    private static final String VALIDATION_QUERY = "SELECT 1";
    private static final String DETAIL_OPEN = "open";
    private static final String DETAIL_ENTITY_COUNT = "entityCount";
    private static final String DETAIL_REASON = "reason";
    private static final String REASON_SESSION_FACTORY_CLOSED = "Hibernate SessionFactory is closed";
    private static final String REASON_SESSION_FACTORY_QUERY_FAILED = "Hibernate validation query failed";
    private static final int ZERO_COUNT = 0;
    private static final int VALIDATION_RESULT = 1;
    private static final int EXPECTED_ENTITY_COUNT = 2;
    private static final String QUERY_FAILURE = "Connection reset";

    @Mock
    private SessionFactory sessionFactory;
    @Mock
    private Session session;
    @Mock
    private NativeQuery<Integer> query;
    @Mock
    private MappingMetamodel metamodel;
    @Mock
    private EntityType<?> firstEntity;
    @Mock
    private EntityType<?> secondEntity;

    @Test
    void reportsUpWhenSessionFactoryIsOpenAndValidationQuerySucceeds() {
        mockDefaults();
        when(sessionFactory.getMetamodel()).thenReturn(metamodel);
        when(metamodel.getEntities()).thenReturn(Set.of(firstEntity, secondEntity));

        HibernateSessionFactoryHealthIndicator indicator = new HibernateSessionFactoryHealthIndicator(sessionFactory);
        Health health = indicator.health();

        assertEquals(Status.UP, health.getStatus());
        assertEquals(true, health.getDetails().get(DETAIL_OPEN));
        assertEquals(EXPECTED_ENTITY_COUNT, health.getDetails().get(DETAIL_ENTITY_COUNT));
        verify(session).close();
    }

    @Test
    void reportsUpWithZeroEntitiesWhenMetamodelIsNull() {
        mockDefaults();
        when(sessionFactory.getMetamodel()).thenReturn(null);

        HibernateSessionFactoryHealthIndicator indicator = new HibernateSessionFactoryHealthIndicator(sessionFactory);
        Health health = indicator.health();

        assertEquals(Status.UP, health.getStatus());
        assertEquals(ZERO_COUNT, health.getDetails().get(DETAIL_ENTITY_COUNT));
    }

    @Test
    void reportsDownWhenSessionFactoryIsClosed() {
        when(sessionFactory.isClosed()).thenReturn(true);

        HibernateSessionFactoryHealthIndicator indicator = new HibernateSessionFactoryHealthIndicator(sessionFactory);
        Health health = indicator.health();

        assertEquals(Status.DOWN, health.getStatus());
        assertEquals(false, health.getDetails().get(DETAIL_OPEN));
        assertEquals(REASON_SESSION_FACTORY_CLOSED, health.getDetails().get(DETAIL_REASON));
    }

    @Test
    void reportsDownWhenValidationQueryFails() {
        when(sessionFactory.isClosed()).thenReturn(false);
        when(sessionFactory.openSession()).thenThrow(new IllegalStateException(QUERY_FAILURE));

        HibernateSessionFactoryHealthIndicator indicator = new HibernateSessionFactoryHealthIndicator(sessionFactory);
        Health health = indicator.health();

        assertEquals(Status.DOWN, health.getStatus());
        assertEquals(REASON_SESSION_FACTORY_QUERY_FAILED, health.getDetails().get(DETAIL_REASON));
    }

    private void mockDefaults() {
        when(sessionFactory.isClosed()).thenReturn(false);
        when(sessionFactory.openSession()).thenReturn(session);
        when(session.createNativeQuery(VALIDATION_QUERY, Integer.class)).thenReturn(query);
        when(query.getSingleResult()).thenReturn(VALIDATION_RESULT);
    }
}
