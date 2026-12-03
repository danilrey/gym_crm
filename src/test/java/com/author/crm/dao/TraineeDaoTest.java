package com.author.crm.dao;

import com.author.crm.dao.impl.TraineeDaoImpl;
import com.author.crm.model.Trainee;
import com.author.crm.model.Trainer;
import com.author.crm.model.Training;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.query.Query;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TraineeDaoTest {
    private static final String USERNAME_PARAMETER = "username";
    private static final String USERNAME = "Test.User";
    private static final String TRAINEE_ID_PARAMETER = "traineeId";
    private static final long TRAINEE_ID = 1L;
    private static final long MISSING_TRAINEE_ID = 2L;

    @Mock
    private SessionFactory sessionFactory;
    @Mock
    private Session session;
    @Mock
    private Query<Trainee> query;
    @Mock
    private Query<Training> trainingQuery;

    @InjectMocks
    private TraineeDaoImpl dao;

    @Test
    void persistsNewTrainee() {
        Trainee entity = new Trainee();
        when(sessionFactory.getCurrentSession()).thenReturn(session);

        Trainee created = dao.create(entity);

        assertSame(entity, created);
        verify(session).persist(entity);
    }

    @Test
    void findsTraineeById() {
        Trainee entity = new Trainee();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.find(Trainee.class, TRAINEE_ID)).thenReturn(entity);

        Optional<Trainee> result = dao.findById(TRAINEE_ID);
        Optional<Trainee> missing = dao.findById(MISSING_TRAINEE_ID);
        Optional<Trainee> noInput = dao.findById(null);

        assertSame(entity, result.orElseThrow());
        assertTrue(missing.isEmpty());
        assertTrue(noInput.isEmpty());
    }

    @Test
    void findByUsernameBindsParameter() {
        Trainee entity = new Trainee();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(anyString(), eq(Trainee.class))).thenReturn(query);
        when(query.setParameter(USERNAME_PARAMETER, USERNAME)).thenReturn(query);
        when(query.uniqueResultOptional()).thenReturn(Optional.of(entity), Optional.empty());

        Optional<Trainee> result = dao.findByUsername(USERNAME);
        Optional<Trainee> missing = dao.findByUsername(USERNAME);
        Optional<Trainee> noInput = dao.findByUsername(null);

        assertSame(entity, result.orElseThrow());
        assertTrue(missing.isEmpty());
        assertTrue(noInput.isEmpty());
    }

    @Test
    void mergesExistingTrainee() {
        Trainee entity = new Trainee();
        entity.setId(TRAINEE_ID);
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.find(Trainee.class, TRAINEE_ID)).thenReturn(new Trainee());

        boolean updated = dao.update(entity);

        assertTrue(updated);
        verify(session).merge(entity);
    }

    @Test
    void skipsUpdateWithoutIdentifierOrExistingProfile() {
        Trainee missing = new Trainee();
        missing.setId(MISSING_TRAINEE_ID);
        when(sessionFactory.getCurrentSession()).thenReturn(session);

        boolean nullUpdated = dao.update(null);
        boolean unidentifiedUpdated = dao.update(new Trainee());
        boolean missingUpdated = dao.update(missing);

        assertFalse(nullUpdated);
        assertFalse(unidentifiedUpdated);
        assertFalse(missingUpdated);
        verify(session, never()).merge(any());
    }

    @Test
    void returnsQueryResults() {
        Trainee entity = new Trainee();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(anyString(), eq(Trainee.class))).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of(entity));

        List<Trainee> results = dao.findAll();

        assertEquals(List.of(entity), results);
    }

    @Test
    void removesAssociatedTrainingsBeforeDeletingTrainee() {
        Trainee trainee = new Trainee();
        trainee.setId(TRAINEE_ID);
        Trainer trainer = new Trainer();
        trainee.getTrainers().add(trainer);
        trainer.getTrainees().add(trainee);
        Training training = new Training();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(anyString(), eq(Trainee.class))).thenReturn(query);
        when(query.setParameter(USERNAME_PARAMETER, USERNAME)).thenReturn(query);
        when(query.uniqueResultOptional()).thenReturn(Optional.of(trainee));
        when(session.createQuery(anyString(), eq(Training.class))).thenReturn(trainingQuery);
        when(trainingQuery.setParameter(TRAINEE_ID_PARAMETER, TRAINEE_ID)).thenReturn(trainingQuery);
        when(trainingQuery.getResultList()).thenReturn(List.of(training));

        boolean deleted = dao.deleteByUsername(USERNAME);

        assertTrue(deleted);
        InOrder removalOrder = inOrder(session);
        removalOrder.verify(session).remove(training);
        removalOrder.verify(session).remove(trainee);
        assertTrue(trainee.getTrainers().isEmpty());
        assertTrue(trainer.getTrainees().isEmpty());
    }

    @Test
    void skipsDeletionWhenIdIsMissing() {
        when(sessionFactory.getCurrentSession()).thenReturn(session);

        boolean nullDeleted = dao.deleteById(null);
        boolean missingDeleted = dao.deleteById(MISSING_TRAINEE_ID);

        assertFalse(nullDeleted);
        assertFalse(missingDeleted);
        verify(session, never()).remove(any());
    }
}
