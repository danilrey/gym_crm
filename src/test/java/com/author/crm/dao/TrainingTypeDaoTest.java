package com.author.crm.dao;

import com.author.crm.domain.model.TrainingType;
import com.author.crm.infrastructure.persistence.dao.TrainingTypeDaoImpl;
import com.author.crm.infrastructure.persistence.entity.TrainingTypeEntity;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.query.Query;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainingTypeDaoTest {
    private static final TrainingType YOGA_TYPE = TrainingType.YOGA;
    private static final String TYPE_PARAMETER = "type";
    private static final long TYPE_ID = 1L;
    private static final long MISSING_TYPE_ID = 2L;

    @Mock
    private SessionFactory sessionFactory;
    @Mock
    private Session session;
    @Mock
    private Query<TrainingTypeEntity> query;
    @Mock
    private Query<Long> countQuery;

    @InjectMocks
    private TrainingTypeDaoImpl dao;

    @Test
    void findsTrainingTypeById() {
        TrainingTypeEntity entity = storedType();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.find(TrainingTypeEntity.class, TYPE_ID)).thenReturn(entity);

        Optional<TrainingType> result = dao.findById(TYPE_ID);
        Optional<TrainingType> missing = dao.findById(MISSING_TYPE_ID);
        Optional<TrainingType> noInput = dao.findById(null);

        assertEquals(YOGA_TYPE, result.orElseThrow());
        assertTrue(missing.isEmpty());
        assertTrue(noInput.isEmpty());
    }

    @Test
    void checksWhetherTrainingTypeExists() {
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(anyString(), eq(Long.class))).thenReturn(countQuery);
        when(countQuery.setParameter(TYPE_PARAMETER, YOGA_TYPE)).thenReturn(countQuery);
        when(countQuery.getSingleResult()).thenReturn(1L, 0L);

        assertTrue(dao.existsByType(YOGA_TYPE));
        assertFalse(dao.existsByType(YOGA_TYPE));
        assertFalse(dao.existsByType(null));
    }

    @Test
    void returnsAllTypesMappedToIds() {
        TrainingTypeEntity entity = storedType();
        when(entity.getId()).thenReturn(TYPE_ID);
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(anyString(), eq(TrainingTypeEntity.class))).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of(entity));

        Map<TrainingType, Long> results = dao.findAllWithIds();

        assertEquals(Map.of(YOGA_TYPE, TYPE_ID), results);
    }

    private static TrainingTypeEntity storedType() {
        TrainingTypeEntity entity = mock(TrainingTypeEntity.class);
        when(entity.getTrainingTypeName()).thenReturn(YOGA_TYPE);

        return entity;
    }
}
