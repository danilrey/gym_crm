package com.author.crm.dao;

import com.author.crm.infrastructure.dao.TrainingDaoImpl;
import com.author.crm.infrastructure.entity.TraineeEntity;
import com.author.crm.infrastructure.entity.TrainerEntity;
import com.author.crm.infrastructure.entity.TrainingEntity;
import com.author.crm.infrastructure.entity.TrainingTypeEntity;
import com.author.crm.infrastructure.entity.UserEntity;
import com.author.crm.model.Training;
import com.author.crm.model.Trainee;
import com.author.crm.model.Trainer;
import com.author.crm.model.TrainingType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.JoinType;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.query.Query;
import org.hibernate.query.criteria.HibernateCriteriaBuilder;
import org.hibernate.query.criteria.JpaCriteriaQuery;
import org.hibernate.query.criteria.JpaFunction;
import org.hibernate.query.criteria.JpaFetch;
import org.hibernate.query.criteria.JpaJoin;
import org.hibernate.query.criteria.JpaPath;
import org.hibernate.query.criteria.JpaPredicate;
import org.hibernate.query.criteria.JpaRoot;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TrainingDaoTest {
    private static final String TYPE_ATTRIBUTE = "type";
    private static final String USERNAME_ATTRIBUTE = "username";
    private static final String TRAINEE_USERNAME = "Trainee.User";
    private static final String DATE_ATTRIBUTE = "date";
    private static final String TRAINING_TYPE_NAME_ATTRIBUTE = "trainingTypeName";
    private static final String NORMALIZED_TYPE_NAME = "yoga";
    private static final String TYPE_NAME_FILTER = " Yoga ";
    private static final String TRAINER_USERNAME = "Trainer.User";
    private static final String TRAINEE_ASSOCIATION = "trainee";
    private static final String TRAINER_ASSOCIATION = "trainer";
    private static final String USER_ASSOCIATION = "user";
    private static final LocalDate FROM_DATE = LocalDate.of(2026, 1, 1);
    private static final String TRAINING_NAME = "Yoga session";
    private static final long TRAINEE_ID = 11L;
    private static final long TRAINER_ID = 12L;
    private static final long TYPE_ID = 13L;
    private static final long TRAINING_ID = 1L;
    private static final long MISSING_TRAINING_ID = 2L;
    private static final int TRAINING_DURATION = 45;

    @Mock
    private SessionFactory sessionFactory;
    @Mock
    private Session session;
    @Mock
    private Query<TrainingEntity> query;

    @Mock
    private HibernateCriteriaBuilder builder;
    @Mock
    private JpaCriteriaQuery<TrainingEntity> criteria;
    @Mock
    private JpaRoot<TrainingEntity> root;
    @Mock
    private JpaFetch<TrainingEntity, Object> fetch;
    @Mock
    private JpaJoin<TrainingEntity, TraineeEntity> traineeJoin;
    @Mock
    private JpaJoin<TrainingEntity, TrainerEntity> trainerJoin;
    @Mock
    private JpaJoin<TraineeEntity, UserEntity> traineeUser;
    @Mock
    private JpaJoin<TrainerEntity, UserEntity> trainerUser;
    @Mock
    private JpaJoin<TrainingEntity, TrainingTypeEntity> typeJoin;
    @Mock
    private JpaPath<String> field;
    @Mock
    private JpaFunction<String> lowercase;
    @Mock
    private JpaPath<LocalDate> date;
    @Mock
    private JpaPredicate usernamePredicate;
    @Mock
    private JpaPredicate datePredicate;
    @Mock
    private JpaPredicate typePredicate;

    @InjectMocks
    private TrainingDaoImpl dao;

    @Test
    void persistsNewTraining() {
        Trainee trainee = new Trainee(TRAINEE_ID);
        Trainer trainer = new Trainer(TRAINER_ID);
        TrainingType type = new TrainingType(TYPE_ID, NORMALIZED_TYPE_NAME);
        Training training = new Training(trainee, trainer, TRAINING_NAME, type, FROM_DATE, TRAINING_DURATION);
        TraineeEntity traineeEntity = new TraineeEntity();
        TrainerEntity trainerEntity = new TrainerEntity();
        TrainingTypeEntity typeEntity = new TrainingTypeEntity();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.getReference(TraineeEntity.class, TRAINEE_ID)).thenReturn(traineeEntity);
        when(session.getReference(TrainerEntity.class, TRAINER_ID)).thenReturn(trainerEntity);
        when(session.getReference(TrainingTypeEntity.class, TYPE_ID)).thenReturn(typeEntity);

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
    void includesDateAndTypeFiltersForTrainee() {
        prepareCriteria();
        when(root.<TrainingEntity, TrainingTypeEntity>join(TYPE_ATTRIBUTE)).thenReturn(typeJoin);
        when(traineeUser.<String>get(USERNAME_ATTRIBUTE)).thenReturn(field);
        when(builder.equal(field, TRAINEE_USERNAME)).thenReturn(usernamePredicate);
        when(root.<LocalDate>get(DATE_ATTRIBUTE)).thenReturn(date);
        when(builder.greaterThanOrEqualTo(date, FROM_DATE)).thenReturn(datePredicate);
        when(typeJoin.<String>get(TRAINING_TYPE_NAME_ATTRIBUTE)).thenReturn(field);
        when(builder.lower(field)).thenReturn(lowercase);
        when(builder.equal(lowercase, NORMALIZED_TYPE_NAME)).thenReturn(typePredicate);
        when(query.getResultList()).thenReturn(List.of(storedTraining()));

        List<Training> results = dao.findTraineeTrainings(TRAINEE_USERNAME, FROM_DATE, null, null, TYPE_NAME_FILTER);

        assertEquals(List.of(TRAINING_NAME), results.stream().map(Training::getName).toList());
        verify(criteria).where(usernamePredicate, datePredicate, typePredicate);
    }

    @Test
    void usesOnlyUsernameForTrainerWithoutOptionalFilters() {
        prepareCriteria();
        when(trainerUser.<String>get(USERNAME_ATTRIBUTE)).thenReturn(field);
        when(builder.equal(field, TRAINER_USERNAME)).thenReturn(usernamePredicate);
        when(query.getResultList()).thenReturn(List.of());

        List<Training> results = dao.findTrainerTrainings(TRAINER_USERNAME, null, null, null);

        assertTrue(results.isEmpty());
        verify(criteria).where(new Predicate[]{usernamePredicate});
    }

    private void prepareCriteria() {
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.getCriteriaBuilder()).thenReturn(builder);
        when(builder.createQuery(TrainingEntity.class)).thenReturn(criteria);
        when(criteria.from(TrainingEntity.class)).thenReturn(root);
        doReturn(fetch).when(root).fetch(anyString(), any(JoinType.class));
        doReturn(fetch).when(fetch).fetch(anyString(), any(JoinType.class));
        when(root.<TrainingEntity, TraineeEntity>join(TRAINEE_ASSOCIATION)).thenReturn(traineeJoin);
        when(root.<TrainingEntity, TrainerEntity>join(TRAINER_ASSOCIATION)).thenReturn(trainerJoin);
        when(traineeJoin.<TraineeEntity, UserEntity>join(USER_ASSOCIATION)).thenReturn(traineeUser);
        when(trainerJoin.<TrainerEntity, UserEntity>join(USER_ASSOCIATION)).thenReturn(trainerUser);
        when(session.createQuery(criteria)).thenReturn(query);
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
