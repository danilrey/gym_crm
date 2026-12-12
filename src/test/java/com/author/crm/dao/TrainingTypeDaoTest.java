package com.author.crm.dao;

import com.author.crm.infrastructure.dao.TrainingTypeDaoImpl;
import com.author.crm.infrastructure.entity.TrainingTypeEntity;
import com.author.crm.model.TrainingType;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.query.Query;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TrainingTypeDaoTest {
    private static final String YOGA_NAME = "Yoga";
    private static final String NAME_PARAMETER = "name";
    private static final String LOWERCASE_YOGA_NAME = "yoga";
    private static final String PADDED_LOWERCASE_YOGA_NAME = " yoga ";
    private static final long TYPE_ID = 1L;
    private static final long MISSING_TYPE_ID = 2L;

    @Mock
    private SessionFactory sessionFactory;
    @Mock
    private Session session;
    @Mock
    private Query<TrainingTypeEntity> query;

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

        assertEquals(new TrainingType(TYPE_ID, YOGA_NAME), result.orElseThrow());
        assertTrue(missing.isEmpty());
        assertTrue(noInput.isEmpty());
    }

    @Test
    void findByNameBindsParameter() {
        TrainingTypeEntity entity = storedType();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(anyString(), eq(TrainingTypeEntity.class))).thenReturn(query);
        when(query.setParameter(NAME_PARAMETER, LOWERCASE_YOGA_NAME)).thenReturn(query);
        when(query.uniqueResultOptional())
                .thenReturn(Optional.of(entity))
                .thenReturn(Optional.empty());

        Optional<TrainingType> result = dao.findByName(PADDED_LOWERCASE_YOGA_NAME);
        Optional<TrainingType> missing = dao.findByName(LOWERCASE_YOGA_NAME);
        Optional<TrainingType> noInput = dao.findByName(null);

        assertEquals(new TrainingType(TYPE_ID, YOGA_NAME), result.orElseThrow());
        assertTrue(missing.isEmpty());
        assertTrue(noInput.isEmpty());
    }

    @Test
    void returnsQueryResults() {
        TrainingTypeEntity entity = storedType();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(anyString(), eq(TrainingTypeEntity.class))).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of(entity));

        List<TrainingType> results = dao.findAll();

        assertEquals(List.of(new TrainingType(TYPE_ID, YOGA_NAME)), results);
    }

    private static TrainingTypeEntity storedType() {
        TrainingTypeEntity entity = mock(TrainingTypeEntity.class);
        when(entity.getId()).thenReturn(TYPE_ID);
        when(entity.getTrainingTypeName()).thenReturn(YOGA_NAME);

        return entity;
    }
}
