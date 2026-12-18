package com.author.crm.infrastructure.persistence.dao;

import com.author.crm.domain.dao.TrainingDao;
import com.author.crm.domain.exception.ResourceNotFoundException;
import com.author.crm.domain.model.TraineeTrainingCriteria;
import com.author.crm.domain.model.TrainerTrainingCriteria;
import com.author.crm.domain.model.Training;
import com.author.crm.domain.model.TrainingType;
import com.author.crm.infrastructure.persistence.entity.TraineeEntity;
import com.author.crm.infrastructure.persistence.entity.TrainerEntity;
import com.author.crm.infrastructure.persistence.entity.TrainingEntity;
import com.author.crm.infrastructure.persistence.entity.TrainingTypeEntity;
import com.author.crm.infrastructure.persistence.mapper.PersistenceMapper;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public class TrainingDaoImpl implements TrainingDao {
    private static final Logger LOG = LoggerFactory.getLogger(TrainingDaoImpl.class);
    private static final String PARAM_ID = "id";
    private static final String PARAM_USERNAME = "username";
    private static final String PARAM_FROM_DATE = "fromDate";
    private static final String PARAM_TO_DATE = "toDate";
    private static final String PARAM_PARTNER_PATTERN = "partnerPattern";
    private static final String PARAM_TRAINING_TYPE = "trainingType";
    private static final String TRAINING_TYPE_NOT_FOUND_TEMPLATE = "Training type does not exist: %s";
    private static final String NAME_TEMPLATE = "%%%s%%";
    private static final String FIND_TRAINING_TYPE_QUERY = "FROM TrainingType tt WHERE tt.trainingTypeName = :trainingType";
    private static final String FIND_ALL_QUERY = """
            SELECT t
            FROM Training t
            JOIN FETCH t.trainee tn
            JOIN FETCH tn.user tnu
            JOIN FETCH t.trainer tr
            JOIN FETCH tr.user tru
            LEFT JOIN FETCH tr.specialization
            JOIN FETCH t.type tp
            """;
    private static final String FIND_BY_ID_QUERY = """
            SELECT t
            FROM Training t
            JOIN FETCH t.trainee tn
            JOIN FETCH tn.user tnu
            JOIN FETCH t.trainer tr
            JOIN FETCH tr.user tru
            LEFT JOIN FETCH tr.specialization
            JOIN FETCH t.type tp
            WHERE t.id = :id
            """;
    private static final String FIND_TRAINEE_TRAININGS_QUERY = """
            SELECT t
            FROM Training t
            JOIN FETCH t.trainee tn
            JOIN FETCH tn.user tnu
            JOIN FETCH t.trainer tr
            JOIN FETCH tr.user tru
            LEFT JOIN FETCH tr.specialization
            JOIN FETCH t.type tp
            WHERE tnu.username = :username
              AND (:fromDate IS NULL OR t.date >= :fromDate)
              AND (:toDate IS NULL OR t.date <= :toDate)
              AND (:partnerPattern IS NULL
                   OR LOWER(tru.firstName) LIKE :partnerPattern
                   OR LOWER(tru.lastName) LIKE :partnerPattern
                   OR LOWER(tru.username) LIKE :partnerPattern)
              AND (:trainingType IS NULL OR tp.trainingTypeName = :trainingType)
            """;
    private static final String FIND_TRAINER_TRAININGS_QUERY = """
            SELECT t
            FROM Training t
            JOIN FETCH t.trainee tn
            JOIN FETCH tn.user tnu
            JOIN FETCH t.trainer tr
            JOIN FETCH tr.user tru
            LEFT JOIN FETCH tr.specialization
            JOIN FETCH t.type tp
            WHERE tru.username = :username
              AND (:fromDate IS NULL OR t.date >= :fromDate)
              AND (:toDate IS NULL OR t.date <= :toDate)
              AND (:partnerPattern IS NULL
                   OR LOWER(tnu.firstName) LIKE :partnerPattern
                   OR LOWER(tnu.lastName) LIKE :partnerPattern
                   OR LOWER(tnu.username) LIKE :partnerPattern)
            """;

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
        entity.setType(resolveTrainingType(session, training.getType()));
        entity.setName(training.getName());
        entity.setDate(training.getDate());
        entity.setDuration(training.getDuration());
        session.persist(entity);
        training.setId(entity.getId());

        return training;
    }

    @Override
    public boolean deleteById(Long id) {
        if (id == null) {
            return false;
        }
        TrainingEntity trainingEntity = sessionFactory.getCurrentSession().find(TrainingEntity.class, id);

        if (trainingEntity == null) {
            return false;
        }
        sessionFactory.getCurrentSession().remove(trainingEntity);

        return true;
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
        List<TrainingEntity> resultList = sessionFactory.getCurrentSession()
                .createQuery(FIND_ALL_QUERY, TrainingEntity.class)
                .getResultList();

        return resultList.stream()
                .map(PersistenceMapper::toTraining)
                .toList();
    }

    @Override
    public List<Training> findTraineeTrainings(String traineeUsername, TraineeTrainingCriteria criteria) {
        LOG.debug("Querying trainee trainings for user: {}, criteria: {}", traineeUsername, criteria);

        LocalDate fromDate = criteria != null ? criteria.fromDate() : null;
        LocalDate toDate = criteria != null ? criteria.toDate() : null;
        String partnerPattern = criteria != null ? toPattern(criteria.trainerName()) : null;
        TrainingType trainingType = criteria != null ? criteria.trainingType() : null;

        return sessionFactory.getCurrentSession()
                .createQuery(FIND_TRAINEE_TRAININGS_QUERY, TrainingEntity.class)
                .setParameter(PARAM_USERNAME, traineeUsername)
                .setParameter(PARAM_FROM_DATE, fromDate)
                .setParameter(PARAM_TO_DATE, toDate)
                .setParameter(PARAM_PARTNER_PATTERN, partnerPattern)
                .setParameter(PARAM_TRAINING_TYPE, trainingType)
                .getResultList()
                .stream()
                .map(PersistenceMapper::toTraining)
                .toList();
    }

    @Override
    public List<Training> findTrainerTrainings(String trainerUsername, TrainerTrainingCriteria criteria) {
        LOG.debug("Querying trainer trainings for user: {}, criteria: {}", trainerUsername, criteria);

        LocalDate fromDate = criteria != null ? criteria.fromDate() : null;
        LocalDate toDate = criteria != null ? criteria.toDate() : null;
        String partnerPattern = criteria != null ? toPattern(criteria.traineeName()) : null;

        return sessionFactory.getCurrentSession()
                .createQuery(FIND_TRAINER_TRAININGS_QUERY, TrainingEntity.class)
                .setParameter(PARAM_USERNAME, trainerUsername)
                .setParameter(PARAM_FROM_DATE, fromDate)
                .setParameter(PARAM_TO_DATE, toDate)
                .setParameter(PARAM_PARTNER_PATTERN, partnerPattern)
                .getResultList()
                .stream()
                .map(PersistenceMapper::toTraining)
                .toList();
    }

    private TrainingTypeEntity resolveTrainingType(Session session, TrainingType type) {
        return session.createQuery(FIND_TRAINING_TYPE_QUERY, TrainingTypeEntity.class)
                .setParameter(PARAM_TRAINING_TYPE, type)
                .uniqueResultOptional()
                .orElseThrow(() -> new ResourceNotFoundException(TRAINING_TYPE_NOT_FOUND_TEMPLATE.formatted(type)));
    }

    private static String toPattern(String partnerName) {
        if (partnerName == null || partnerName.isBlank()) {
            return null;
        }

        return NAME_TEMPLATE.formatted(partnerName.trim().toLowerCase());
    }
}
