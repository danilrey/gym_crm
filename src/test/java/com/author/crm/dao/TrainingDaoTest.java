package com.author.crm.dao;

import com.author.crm.dao.impl.TrainingDaoImpl;
import com.author.crm.model.Training;
import com.author.crm.model.Trainee;
import com.author.crm.model.Trainer;
import com.author.crm.model.TrainingType;
import com.author.crm.model.User;
import jakarta.persistence.criteria.Predicate;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.query.Query;
import org.hibernate.query.criteria.HibernateCriteriaBuilder;
import org.hibernate.query.criteria.JpaCriteriaQuery;
import org.hibernate.query.criteria.JpaFunction;
import org.hibernate.query.criteria.JpaJoin;
import org.hibernate.query.criteria.JpaPath;
import org.hibernate.query.criteria.JpaPredicate;
import org.hibernate.query.criteria.JpaRoot;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
    private static final long TRAINING_ID = 1L;
    private static final long MISSING_TRAINING_ID = 2L;

    @Mock
    private SessionFactory sessionFactory;
    @Mock
    private Session session;
    @Mock
    private Query<Training> query;

    @Mock
    private HibernateCriteriaBuilder builder;
    @Mock
    private JpaCriteriaQuery<Training> criteria;
    @Mock
    private JpaRoot<Training> root;
    @Mock
    private JpaJoin<Training, Trainee> traineeJoin;
    @Mock
    private JpaJoin<Training, Trainer> trainerJoin;
    @Mock
    private JpaJoin<Trainee, User> traineeUser;
    @Mock
    private JpaJoin<Trainer, User> trainerUser;
    @Mock
    private JpaJoin<Training, TrainingType> typeJoin;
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
        Training entity = new Training();
        when(sessionFactory.getCurrentSession()).thenReturn(session);

        Training created = dao.create(entity);

        assertSame(entity, created);
        verify(session).persist(entity);
    }

    @Test
    void findsTrainingById() {
        Training entity = new Training();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.find(Training.class, TRAINING_ID)).thenReturn(entity);

        Optional<Training> result = dao.findById(TRAINING_ID);
        Optional<Training> missing = dao.findById(MISSING_TRAINING_ID);
        Optional<Training> noInput = dao.findById(null);

        assertSame(entity, result.orElseThrow());
        assertTrue(missing.isEmpty());
        assertTrue(noInput.isEmpty());
    }

    @Test
    void returnsQueryResults() {
        Training entity = new Training();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(anyString(), eq(Training.class))).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of(entity));

        List<Training> results = dao.findAll();

        assertEquals(List.of(entity), results);
    }

    @Test
    void includesDateAndTypeFiltersForTrainee() {
        prepareCriteria();
        when(root.<Training, TrainingType>join(TYPE_ATTRIBUTE)).thenReturn(typeJoin);
        when(traineeUser.<String>get(USERNAME_ATTRIBUTE)).thenReturn(field);
        when(builder.equal(field, TRAINEE_USERNAME)).thenReturn(usernamePredicate);
        when(root.<LocalDate>get(DATE_ATTRIBUTE)).thenReturn(date);
        when(builder.greaterThanOrEqualTo(date, FROM_DATE)).thenReturn(datePredicate);
        when(typeJoin.<String>get(TRAINING_TYPE_NAME_ATTRIBUTE)).thenReturn(field);
        when(builder.lower(field)).thenReturn(lowercase);
        when(builder.equal(lowercase, NORMALIZED_TYPE_NAME)).thenReturn(typePredicate);
        List<Training> trainings = List.of(new Training());
        when(query.getResultList()).thenReturn(trainings);

        List<Training> results = dao.findTraineeTrainings(TRAINEE_USERNAME, FROM_DATE, null, null, TYPE_NAME_FILTER);

        assertEquals(trainings, results);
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
        when(builder.createQuery(Training.class)).thenReturn(criteria);
        when(criteria.from(Training.class)).thenReturn(root);
        when(root.<Training, Trainee>join(TRAINEE_ASSOCIATION)).thenReturn(traineeJoin);
        when(root.<Training, Trainer>join(TRAINER_ASSOCIATION)).thenReturn(trainerJoin);
        when(traineeJoin.<Trainee, User>join(USER_ASSOCIATION)).thenReturn(traineeUser);
        when(trainerJoin.<Trainer, User>join(USER_ASSOCIATION)).thenReturn(trainerUser);
        when(session.createQuery(criteria)).thenReturn(query);
    }
}
