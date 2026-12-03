package com.author.crm.dao;

import com.author.crm.dao.impl.TrainingTypeDaoImpl;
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
    private static final long TYPE_ID = 1L;
    private static final long MISSING_TYPE_ID = 2L;

    @Mock
    private SessionFactory sessionFactory;
    @Mock
    private Session session;
    @Mock
    private Query<TrainingType> query;

    @InjectMocks
    private TrainingTypeDaoImpl dao;

    @Test
    void findsTrainingTypeById() {
        TrainingType entity = new TrainingType(YOGA_NAME);
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.find(TrainingType.class, TYPE_ID)).thenReturn(entity);

        Optional<TrainingType> result = dao.findById(TYPE_ID);
        Optional<TrainingType> missing = dao.findById(MISSING_TYPE_ID);
        Optional<TrainingType> noInput = dao.findById(null);

        assertSame(entity, result.orElseThrow());
        assertTrue(missing.isEmpty());
        assertTrue(noInput.isEmpty());
    }

    @Test
    void findByNameBindsParameter() {
        TrainingType entity = new TrainingType(YOGA_NAME);
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(anyString(), eq(TrainingType.class))).thenReturn(query);
        when(query.setParameter(NAME_PARAMETER, LOWERCASE_YOGA_NAME)).thenReturn(query);
        when(query.uniqueResultOptional()).thenReturn(Optional.of(entity), Optional.empty());

        Optional<TrainingType> result = dao.findByName(LOWERCASE_YOGA_NAME);
        Optional<TrainingType> missing = dao.findByName(LOWERCASE_YOGA_NAME);
        Optional<TrainingType> noInput = dao.findByName(null);

        assertSame(entity, result.orElseThrow());
        assertTrue(missing.isEmpty());
        assertTrue(noInput.isEmpty());
    }

    @Test
    void returnsQueryResults() {
        TrainingType entity = new TrainingType(YOGA_NAME);
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(anyString(), eq(TrainingType.class))).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of(entity));

        List<TrainingType> results = dao.findAll();

        assertEquals(List.of(entity), results);
    }
}
