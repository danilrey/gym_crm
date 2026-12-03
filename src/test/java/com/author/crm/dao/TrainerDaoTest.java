package com.author.crm.dao;

import com.author.crm.dao.impl.TrainerDaoImpl;
import com.author.crm.model.Trainer;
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
class TrainerDaoTest {
    private static final String USERNAME_PARAMETER = "username";
    private static final String USERNAME = "Test.User";
    private static final String TRAINEE_USERNAME_PARAMETER = "traineeUsername";
    private static final long TRAINER_ID = 1L;
    private static final long MISSING_TRAINER_ID = 2L;

    @Mock
    private SessionFactory sessionFactory;
    @Mock
    private Session session;
    @Mock
    private Query<Trainer> query;

    @InjectMocks
    private TrainerDaoImpl dao;

    @Test
    void persistsNewTrainer() {
        Trainer entity = new Trainer();
        when(sessionFactory.getCurrentSession()).thenReturn(session);

        Trainer created = dao.create(entity);

        assertSame(entity, created);
        verify(session).persist(entity);
    }

    @Test
    void findsTrainerById() {
        Trainer entity = new Trainer();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.find(Trainer.class, TRAINER_ID)).thenReturn(entity);

        Optional<Trainer> result = dao.findById(TRAINER_ID);
        Optional<Trainer> missing = dao.findById(MISSING_TRAINER_ID);
        Optional<Trainer> noInput = dao.findById(null);

        assertSame(entity, result.orElseThrow());
        assertTrue(missing.isEmpty());
        assertTrue(noInput.isEmpty());
    }

    @Test
    void findByUsernameBindsParameter() {
        Trainer entity = new Trainer();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(anyString(), eq(Trainer.class))).thenReturn(query);
        when(query.setParameter(USERNAME_PARAMETER, USERNAME)).thenReturn(query);
        when(query.uniqueResultOptional()).thenReturn(Optional.of(entity), Optional.empty());

        Optional<Trainer> result = dao.findByUsername(USERNAME);
        Optional<Trainer> missing = dao.findByUsername(USERNAME);
        Optional<Trainer> noInput = dao.findByUsername(null);

        assertSame(entity, result.orElseThrow());
        assertTrue(missing.isEmpty());
        assertTrue(noInput.isEmpty());
    }

    @Test
    void mergesExistingTrainer() {
        Trainer entity = new Trainer();
        entity.setId(TRAINER_ID);
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.find(Trainer.class, TRAINER_ID)).thenReturn(new Trainer());

        boolean updated = dao.update(entity);

        assertTrue(updated);
        verify(session).merge(entity);
    }

    @Test
    void skipsUpdateWithoutIdentifierOrExistingProfile() {
        Trainer missing = new Trainer();
        missing.setId(MISSING_TRAINER_ID);
        when(sessionFactory.getCurrentSession()).thenReturn(session);

        boolean nullUpdated = dao.update(null);
        boolean unidentifiedUpdated = dao.update(new Trainer());
        boolean missingUpdated = dao.update(missing);

        assertFalse(nullUpdated);
        assertFalse(unidentifiedUpdated);
        assertFalse(missingUpdated);
        verify(session, never()).merge(any());
    }

    @Test
    void returnsQueryResults() {
        Trainer entity = new Trainer();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(anyString(), eq(Trainer.class))).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of(entity));

        List<Trainer> results = dao.findAll();

        assertEquals(List.of(entity), results);
    }

    @Test
    void bindsTraineeUsernameForUnassignedTrainers() {
        Trainer trainer = new Trainer();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(anyString(), eq(Trainer.class))).thenReturn(query);
        when(query.setParameter(TRAINEE_USERNAME_PARAMETER, USERNAME)).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of(trainer));

        List<Trainer> results = dao.findUnassignedTrainersByTraineeUsername(USERNAME);

        assertEquals(List.of(trainer), results);
    }
}
