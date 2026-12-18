package com.author.crm.dao;

import com.author.crm.domain.model.Trainee;
import com.author.crm.domain.model.TraineeTrainingCriteria;
import com.author.crm.domain.model.Trainer;
import com.author.crm.domain.model.TrainerTrainingCriteria;
import com.author.crm.domain.model.Training;
import com.author.crm.domain.model.TrainingType;
import com.author.crm.infrastructure.persistence.dao.TrainingDaoImpl;
import com.author.crm.infrastructure.persistence.entity.TraineeEntity;
import com.author.crm.infrastructure.persistence.entity.TrainerEntity;
import com.author.crm.infrastructure.persistence.entity.TrainingEntity;
import com.author.crm.infrastructure.persistence.entity.TrainingTypeEntity;
import com.author.crm.infrastructure.persistence.entity.UserEntity;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.query.Query;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainingDaoTest {
    private static final String TRAINEE_USERNAME = "Trainee.User";
    private static final String TRAINER_USERNAME = "Trainer.User";
    private static final TrainingType YOGA_TYPE = TrainingType.YOGA;
    private static final String PARTNER_FILTER = " Coach ";
    private static final LocalDate FROM_DATE = LocalDate.of(2026, 1, 1);
    private static final LocalDate TO_DATE = LocalDate.of(2026, 1, 31);
    private static final String TRAINING_NAME = "Yoga session";
    private static final long TRAINEE_ID = 11L;
    private static final long TRAINER_ID = 12L;
    private static final long TRAINING_ID = 1L;
    private static final long MISSING_TRAINING_ID = 2L;
    private static final int TRAINING_DURATION = 45;
    private static final String TRAINING_TYPE = "trainingType";
    private static final String WHERE_TRU_USERNAME_USERNAME = "WHERE tru.username = :username";
    private static final String USERNAME = "username";
    private static final String FROM_DATE_PARAM = "fromDate";
    private static final String TO_DATE_PARAM = "toDate";
    private static final String PARTNER_PATTERN = "partnerPattern";
    private static final String WHERE_TNU_USERNAME_USERNAME = "WHERE tnu.username = :username";
    private static final String TRAINING_TYPE_IS_NULL_OR_TP_TRAINING_TYPE_NAME_TRAINING_TYPE = ":trainingType IS NULL OR tp.trainingTypeName = :trainingType";
    private static final String COACH = "%coach%";

    @Mock
    private SessionFactory sessionFactory;
    @Mock
    private Session session;
    @Mock
    private Query<TrainingEntity> query;
    @Mock
    private Query<TrainingTypeEntity> typeQuery;

    @InjectMocks
    private TrainingDaoImpl dao;

    @Test
    void persistsNewTraining() {
        Trainee trainee = new Trainee(TRAINEE_ID);
        Trainer trainer = new Trainer(TRAINER_ID);
        Training training = new Training(trainee, trainer, TRAINING_NAME, YOGA_TYPE, FROM_DATE, TRAINING_DURATION);
        TraineeEntity traineeEntity = new TraineeEntity();
        TrainerEntity trainerEntity = new TrainerEntity();
        TrainingTypeEntity typeEntity = new TrainingTypeEntity();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.getReference(TraineeEntity.class, TRAINEE_ID)).thenReturn(traineeEntity);
        when(session.getReference(TrainerEntity.class, TRAINER_ID)).thenReturn(trainerEntity);
        when(session.createQuery(anyString(), eq(TrainingTypeEntity.class))).thenReturn(typeQuery);
        when(typeQuery.setParameter(TRAINING_TYPE, YOGA_TYPE)).thenReturn(typeQuery);
        when(typeQuery.uniqueResultOptional()).thenReturn(Optional.of(typeEntity));

        Training created = dao.create(training);

        ArgumentCaptor<TrainingEntity> persisted = ArgumentCaptor.forClass(TrainingEntity.class);
        verify(session).persist(persisted.capture());
        TrainingEntity entity = persisted.getValue();
        assertSame(training, created);
        assertSame(traineeEntity, entity.getTrainee());
        assertSame(trainerEntity, entity.getTrainer());
        assertSame(typeEntity, entity.getType());
        assertEquals(TRAINING_NAME, entity.getName());
        assertEquals(FROM_DATE, entity.getDate());
        assertEquals(TRAINING_DURATION, entity.getDuration());
    }

    @Test
    void deletesTrainingByIdWhenPresentAndSkipsWhenMissing() {
        TrainingEntity entity = storedTraining();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.find(TrainingEntity.class, TRAINING_ID)).thenReturn(entity);
        when(session.find(TrainingEntity.class, MISSING_TRAINING_ID)).thenReturn(null);

        assertTrue(dao.deleteById(TRAINING_ID));
        assertFalse(dao.deleteById(MISSING_TRAINING_ID));
        assertFalse(dao.deleteById(null));
        verify(session).remove(entity);
        verify(session, never()).remove(null);
    }

    @Test
    void findsTrainingById() {
        TrainingEntity entity = storedTraining();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(anyString(), eq(TrainingEntity.class))).thenReturn(query);
        when(query.setParameter(anyString(), any())).thenReturn(query);
        when(query.uniqueResult()).thenReturn(entity).thenReturn(null);

        Optional<Training> result = dao.findById(TRAINING_ID);
        Optional<Training> missing = dao.findById(MISSING_TRAINING_ID);
        Optional<Training> noInput = dao.findById(null);

        Training found = result.orElseThrow();
        assertEquals(TRAINING_NAME, found.getName());
        assertEquals(FROM_DATE, found.getDate());
        assertEquals(TRAINING_DURATION, found.getDuration());
        assertTrue(missing.isEmpty());
        assertTrue(noInput.isEmpty());
    }

    @Test
    void returnsQueryResults() {
        TrainingEntity entity = storedTraining();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(anyString(), eq(TrainingEntity.class))).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of(entity));

        List<Training> results = dao.findAll();

        assertEquals(List.of(TRAINING_NAME), results.stream().map(Training::getName).toList());
    }

    @Test
    void bindsTraineeTrainingFiltersToStaticHqlQuery() {
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(anyString(), eq(TrainingEntity.class))).thenReturn(query);
        when(query.setParameter(anyString(), any())).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of(storedTraining()));

        List<Training> results = dao.findTraineeTrainings(
                TRAINEE_USERNAME, new TraineeTrainingCriteria(FROM_DATE, TO_DATE, PARTNER_FILTER, YOGA_TYPE));

        assertEquals(List.of(TRAINING_NAME), results.stream().map(Training::getName).toList());
        ArgumentCaptor<String> hqlCaptor = ArgumentCaptor.forClass(String.class);
        verify(session).createQuery(hqlCaptor.capture(), eq(TrainingEntity.class));
        String hql = hqlCaptor.getValue();
        assertTrue(hql.contains(WHERE_TNU_USERNAME_USERNAME));
        assertTrue(hql.contains(TRAINING_TYPE_IS_NULL_OR_TP_TRAINING_TYPE_NAME_TRAINING_TYPE));
        verify(query).setParameter(USERNAME, TRAINEE_USERNAME);
        verify(query).setParameter(FROM_DATE_PARAM, FROM_DATE);
        verify(query).setParameter(TO_DATE_PARAM, TO_DATE);
        verify(query).setParameter(PARTNER_PATTERN, COACH);
        verify(query).setParameter(TRAINING_TYPE, YOGA_TYPE);
    }

    @Test
    void bindsNullOptionalFiltersForTrainerTrainingQuery() {
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(anyString(), eq(TrainingEntity.class))).thenReturn(query);
        when(query.setParameter(anyString(), any())).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of());

        List<Training> results = dao.findTrainerTrainings(
                TRAINER_USERNAME, new TrainerTrainingCriteria(null, null, "   "));

        assertTrue(results.isEmpty());
        ArgumentCaptor<String> hqlCaptor = ArgumentCaptor.forClass(String.class);
        verify(session).createQuery(hqlCaptor.capture(), eq(TrainingEntity.class));
        assertTrue(hqlCaptor.getValue().contains(WHERE_TRU_USERNAME_USERNAME));
        verify(query).setParameter(USERNAME, TRAINER_USERNAME);
        verify(query).setParameter(FROM_DATE_PARAM, null);
        verify(query).setParameter(TO_DATE_PARAM, null);
        verify(query).setParameter(PARTNER_PATTERN, null);
    }

    private static TrainingEntity storedTraining() {
        TraineeEntity trainee = new TraineeEntity();
        trainee.setUser(new UserEntity());
        TrainerEntity trainer = new TrainerEntity();
        trainer.setUser(new UserEntity());

        TrainingEntity entity = new TrainingEntity();
        entity.setTrainee(trainee);
        entity.setTrainer(trainer);
        entity.setName(TRAINING_NAME);
        entity.setDate(FROM_DATE);
        entity.setDuration(TRAINING_DURATION);

        return entity;
    }
}
