package com.author.crm.dao;

import com.author.crm.infrastructure.persistence.dao.TrainerDaoImpl;
import com.author.crm.infrastructure.persistence.entity.TrainerEntity;
import com.author.crm.infrastructure.persistence.entity.TrainingTypeEntity;
import com.author.crm.infrastructure.persistence.entity.UserEntity;
import com.author.crm.domain.model.Trainer;
import com.author.crm.domain.model.TrainingType;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.query.Query;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
    private static final String USERNAMES_PARAMETER = "usernames";
    private static final String USERNAME = "Test.User";
    private static final String TRAINEE_USERNAME_PARAMETER = "traineeUsername";
    private static final TrainingType SPECIALIZATION_NAME = TrainingType.YOGA;
    private static final String UPDATED_FIRST_NAME = "Updated";
    private static final long TRAINER_ID = 1L;
    private static final long MISSING_TRAINER_ID = 2L;
    private static final String TRAINING_TYPE = "trainingType";

    @Mock
    private SessionFactory sessionFactory;
    @Mock
    private Session session;
    @Mock
    private Query<TrainerEntity> query;
    @Mock
    private Query<TrainingTypeEntity> typeQuery;

    @InjectMocks
    private TrainerDaoImpl dao;

    @Test
    void persistsNewTrainer() {
        Trainer trainer = new Trainer();
        trainer.getUser().setUsername(USERNAME);
        trainer.setSpecialization(SPECIALIZATION_NAME);
        TrainingTypeEntity specialization = new TrainingTypeEntity();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(anyString(), eq(TrainingTypeEntity.class))).thenReturn(typeQuery);
        when(typeQuery.setParameter(TRAINING_TYPE, SPECIALIZATION_NAME)).thenReturn(typeQuery);
        when(typeQuery.uniqueResultOptional()).thenReturn(Optional.of(specialization));

        Trainer created = dao.create(trainer);

        ArgumentCaptor<TrainerEntity> persisted = ArgumentCaptor.forClass(TrainerEntity.class);
        verify(session).persist(persisted.capture());
        assertEquals(USERNAME, persisted.getValue().getUser().getUsername());
        assertSame(specialization, persisted.getValue().getSpecialization());
        assertEquals(USERNAME, created.getUser().getUsername());
    }

    @Test
    void findsTrainerById() {
        TrainerEntity entity = storedTrainer();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(anyString(), eq(TrainerEntity.class))).thenReturn(query);
        when(query.setParameter(anyString(), any())).thenReturn(query);
        when(query.uniqueResultOptional())
                .thenReturn(Optional.of(entity))
                .thenReturn(Optional.empty());

        Optional<Trainer> result = dao.findById(TRAINER_ID);
        Optional<Trainer> missing = dao.findById(MISSING_TRAINER_ID);
        Optional<Trainer> noInput = dao.findById(null);

        assertEquals(USERNAME, result.orElseThrow().getUser().getUsername());
        assertTrue(missing.isEmpty());
        assertTrue(noInput.isEmpty());
    }

    @Test
    void findByUsernameBindsParameter() {
        TrainerEntity entity = storedTrainer();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(anyString(), eq(TrainerEntity.class))).thenReturn(query);
        when(query.setParameter(anyString(), any())).thenReturn(query);
        when(query.uniqueResultOptional())
                .thenReturn(Optional.of(entity))
                .thenReturn(Optional.empty());

        Optional<Trainer> result = dao.findByUsername(USERNAME);
        Optional<Trainer> missing = dao.findByUsername(USERNAME);
        Optional<Trainer> noInput = dao.findByUsername(null);

        assertEquals(USERNAME, result.orElseThrow().getUser().getUsername());
        assertTrue(missing.isEmpty());
        assertTrue(noInput.isEmpty());
        verify(query, atLeastOnce()).setParameter(USERNAME_PARAMETER, USERNAME);
    }

    @Test
    void updatesManagedTrainer() {
        Trainer changes = new Trainer(TRAINER_ID);
        changes.getUser().setFirstName(UPDATED_FIRST_NAME);
        changes.setSpecialization(SPECIALIZATION_NAME);
        TrainerEntity stored = storedTrainer();
        TrainingTypeEntity specialization = new TrainingTypeEntity();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.getReference(TrainerEntity.class, TRAINER_ID)).thenReturn(stored);
        when(session.createQuery(anyString(), eq(TrainingTypeEntity.class))).thenReturn(typeQuery);
        when(typeQuery.setParameter(TRAINING_TYPE, SPECIALIZATION_NAME)).thenReturn(typeQuery);
        when(typeQuery.uniqueResultOptional()).thenReturn(Optional.of(specialization));

        dao.update(changes);

        assertEquals(UPDATED_FIRST_NAME, stored.getUser().getFirstName());
        assertSame(specialization, stored.getSpecialization());
        verify(session).getReference(TrainerEntity.class, TRAINER_ID);
    }

    @Test
    void returnsQueryResults() {
        TrainerEntity entity = storedTrainer();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(anyString(), eq(TrainerEntity.class))).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of(entity));

        List<Trainer> results = dao.findAll();

        assertEquals(List.of(USERNAME), results.stream().map(t -> t.getUser().getUsername()).toList());
    }

    @Test
    void bindsTraineeUsernameForUnassignedTrainers() {
        TrainerEntity trainer = storedTrainer();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(anyString(), eq(TrainerEntity.class))).thenReturn(query);
        when(query.setParameter(TRAINEE_USERNAME_PARAMETER, USERNAME)).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of(trainer));

        List<Trainer> results = dao.findUnassignedTrainersByTraineeUsername(USERNAME);

        assertEquals(List.of(USERNAME), results.stream().map(t -> t.getUser().getUsername()).toList());
    }

    @Test
    void findsTrainersByUsernamesInBatchAndSkipsEmptyInput() {
        TrainerEntity trainer = storedTrainer();
        List<String> usernames = List.of(USERNAME);
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(anyString(), eq(TrainerEntity.class))).thenReturn(query);
        when(query.setParameter(USERNAMES_PARAMETER, usernames)).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of(trainer));

        List<Trainer> results = dao.findByUsernames(usernames);
        List<Trainer> empty = dao.findByUsernames(List.of());
        List<Trainer> nullResult = dao.findByUsernames(null);

        assertEquals(List.of(USERNAME), results.stream().map(t -> t.getUser().getUsername()).toList());
        assertTrue(empty.isEmpty());
        assertTrue(nullResult.isEmpty());
    }

    private static TrainerEntity storedTrainer() {
        UserEntity user = new UserEntity();
        TrainerEntity entity = new TrainerEntity();

        user.setUsername(USERNAME);
        entity.setUser(user);

        return entity;
    }
}
