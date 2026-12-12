package com.author.crm.infrastructure.dao;

import com.author.crm.dao.TrainingDao;
import com.author.crm.infrastructure.entity.TraineeEntity;
import com.author.crm.infrastructure.entity.TrainerEntity;
import com.author.crm.infrastructure.entity.TrainingEntity;
import com.author.crm.infrastructure.entity.TrainingTypeEntity;
import com.author.crm.infrastructure.entity.UserEntity;
import com.author.crm.model.Training;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Fetch;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class TrainingDaoImpl implements TrainingDao {
    private static final Logger LOG = LoggerFactory.getLogger(TrainingDaoImpl.class);
    private static final String PARAM_ID = "id";
    private static final String FIND_ALL_QUERY = """
            SELECT t
            FROM Training t
            JOIN FETCH t.trainee tn
            JOIN FETCH tn.user
            JOIN FETCH t.trainer tr
            JOIN FETCH tr.user
            LEFT JOIN FETCH tr.specialization
            JOIN FETCH t.type
            """;
    private static final String FIND_BY_ID_QUERY = """
            SELECT t
            FROM Training t
            JOIN FETCH t.trainee tn
            JOIN FETCH tn.user
            JOIN FETCH t.trainer tr
            JOIN FETCH tr.user
            LEFT JOIN FETCH tr.specialization
            JOIN FETCH t.type
            WHERE t.id = :id
            """;
    private static final String PROP_TRAINEE = "trainee";
    private static final String PROP_TRAINER = "trainer";
    private static final String PROP_SPECIALIZATION = "specialization";
    private static final String PROP_USER = "user";
    private static final String PROP_TYPE = "type";
    private static final String PROP_DATE = "date";
    private static final String PROP_FIRST_NAME = "firstName";
    private static final String PROP_LAST_NAME = "lastName";
    private static final String PROP_USERNAME = "username";
    private static final String PROP_TRAINING_TYPE_NAME = "trainingTypeName";
    private static final String NAME_TEMPLATE = "%%%s%%";

    private final SessionFactory sessionFactory;

    public TrainingDaoImpl(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    @Override
    public Training create(Training training) {
        LOG.debug("Creating training: {}", training.getName());

        Session session = sessionFactory.getCurrentSession();
        TrainingEntity entity = new TrainingEntity();

        entity.setTrainee(session.getReference(TraineeEntity.class, training.getTraineeId()));
        entity.setTrainer(session.getReference(TrainerEntity.class, training.getTrainerId()));
        entity.setType(session.getReference(TrainingTypeEntity.class, training.getType().getId()));
        entity.setName(training.getName());
        entity.setDate(training.getDate());
        entity.setDuration(training.getDuration());
        session.persist(entity);
        training.setId(entity.getId());

        return training;
    }

    @Override
    public Optional<Training> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        TrainingEntity trainingEntity = sessionFactory.getCurrentSession()
                .createQuery(FIND_BY_ID_QUERY, TrainingEntity.class)
                .setParameter(PARAM_ID, id)
                .uniqueResult();

        return Optional.ofNullable(trainingEntity)
                .map(PersistenceMapper::toTraining);
    }

    @Override
    public List<Training> findAll() {
        List<TrainingEntity> resultList = sessionFactory.getCurrentSession().createQuery(FIND_ALL_QUERY, TrainingEntity.class).getResultList();

        return resultList.stream()
                .map(PersistenceMapper::toTraining)
                .toList();
    }

    @Override
    public List<Training> findTraineeTrainings(String traineeUsername, LocalDate fromDate, LocalDate toDate, String trainerName, String trainingTypeName) {
        LOG.debug("Querying trainee trainings for user: {}, from: {}, to: {}, trainer: {}, type: {}",
                traineeUsername, fromDate, toDate, trainerName, trainingTypeName);

        Session session = sessionFactory.getCurrentSession();
        CriteriaBuilder cb = session.getCriteriaBuilder();
        CriteriaQuery<TrainingEntity> cq = cb.createQuery(TrainingEntity.class);
        Root<TrainingEntity> root = cq.from(TrainingEntity.class);

        fetchTrainingGraph(root);

        Join<TrainingEntity, TraineeEntity> traineeJoin = root.join(PROP_TRAINEE);
        Join<TraineeEntity, UserEntity> traineeUserJoin = traineeJoin.join(PROP_USER);
        Join<TrainingEntity, TrainerEntity> trainerJoin = root.join(PROP_TRAINER);
        Join<TrainerEntity, UserEntity> trainerUserJoin = trainerJoin.join(PROP_USER);
        Join<TrainingEntity, TrainingTypeEntity> typeJoin = root.join(PROP_TYPE);
        List<Predicate> predicates = new ArrayList<>();

        predicates.add(cb.equal(traineeUserJoin.get(PROP_USERNAME), traineeUsername));
        addDateRangePredicates(cb, root, predicates, fromDate, toDate);
        addPersonNamePredicate(cb, trainerUserJoin, predicates, trainerName);

        if (trainingTypeName != null && !trainingTypeName.isBlank()) {
            predicates.add(cb.equal(cb.lower(typeJoin.get(PROP_TRAINING_TYPE_NAME)), trainingTypeName.trim().toLowerCase()));
        }
        cq.where(predicates.toArray(Predicate[]::new));

        List<TrainingEntity> resultList = session.createQuery(cq).getResultList();

        return resultList.stream()
                .map(PersistenceMapper::toTraining)
                .toList();
    }

    @Override
    public List<Training> findTrainerTrainings(String trainerUsername, LocalDate fromDate, LocalDate toDate, String traineeName) {
        LOG.debug("Querying trainer trainings for user: {}, from: {}, to: {}, trainee: {}",
                trainerUsername, fromDate, toDate, traineeName);

        Session session = sessionFactory.getCurrentSession();
        CriteriaBuilder cb = session.getCriteriaBuilder();
        CriteriaQuery<TrainingEntity> cq = cb.createQuery(TrainingEntity.class);
        Root<TrainingEntity> root = cq.from(TrainingEntity.class);

        fetchTrainingGraph(root);

        Join<TrainingEntity, TrainerEntity> trainerJoin = root.join(PROP_TRAINER);
        Join<TrainerEntity, UserEntity> trainerUserJoin = trainerJoin.join(PROP_USER);
        Join<TrainingEntity, TraineeEntity> traineeJoin = root.join(PROP_TRAINEE);
        Join<TraineeEntity, UserEntity> traineeUserJoin = traineeJoin.join(PROP_USER);
        List<Predicate> predicates = new ArrayList<>();

        predicates.add(cb.equal(trainerUserJoin.get(PROP_USERNAME), trainerUsername));
        addDateRangePredicates(cb, root, predicates, fromDate, toDate);
        addPersonNamePredicate(cb, traineeUserJoin, predicates, traineeName);
        cq.where(predicates.toArray(Predicate[]::new));

        List<TrainingEntity> trainingEntities = session.createQuery(cq).getResultList();

        return trainingEntities.stream()
                .map(PersistenceMapper::toTraining)
                .toList();
    }

    private void addDateRangePredicates(CriteriaBuilder cb, Root<TrainingEntity> root, List<Predicate> predicates, LocalDate fromDate, LocalDate toDate) {
        if (fromDate != null) {
            predicates.add(cb.greaterThanOrEqualTo(root.get(PROP_DATE), fromDate));
        }

        if (toDate != null) {
            predicates.add(cb.lessThanOrEqualTo(root.get(PROP_DATE), toDate));
        }
    }

    private void fetchTrainingGraph(Root<TrainingEntity> root) {
        root.fetch(PROP_TRAINEE, JoinType.LEFT).fetch(PROP_USER, JoinType.LEFT);

        Fetch<Object,Object> trainerFetch = root.fetch(PROP_TRAINER, JoinType.LEFT);

        trainerFetch.fetch(PROP_USER, JoinType.LEFT);
        trainerFetch.fetch(PROP_SPECIALIZATION, JoinType.LEFT);
        root.fetch(PROP_TYPE, JoinType.LEFT);
    }

    private void addPersonNamePredicate(CriteriaBuilder cb, Join<?, UserEntity> userJoin, List<Predicate> predicates, String name) {
        if (name != null && !name.isBlank()) {
            String pattern = NAME_TEMPLATE.formatted(name.trim().toLowerCase());

            predicates.add(cb.or(
                    cb.like(cb.lower(userJoin.get(PROP_FIRST_NAME)), pattern),
                    cb.like(cb.lower(userJoin.get(PROP_LAST_NAME)), pattern),
                    cb.like(cb.lower(userJoin.get(PROP_USERNAME)), pattern)
            ));
        }
    }
}
