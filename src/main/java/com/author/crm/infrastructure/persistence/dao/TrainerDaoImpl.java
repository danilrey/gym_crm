package com.author.crm.infrastructure.persistence.dao;

import com.author.crm.domain.dao.TrainerDao;
import com.author.crm.domain.exception.ResourceNotFoundException;
import com.author.crm.domain.model.Trainer;
import com.author.crm.domain.model.TrainingType;
import com.author.crm.domain.model.User;
import com.author.crm.infrastructure.persistence.entity.TrainerEntity;
import com.author.crm.infrastructure.persistence.entity.TrainingTypeEntity;
import com.author.crm.infrastructure.persistence.entity.UserEntity;
import com.author.crm.infrastructure.persistence.mapper.PersistenceMapper;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public class TrainerDaoImpl implements TrainerDao {
    private static final Logger LOG = LoggerFactory.getLogger(TrainerDaoImpl.class);
    private static final String PARAM_USERNAME = "username";
    private static final String PARAM_USERNAMES = "usernames";
    private static final String PARAM_TRAINEE_USERNAME = "traineeUsername";
    private static final String PARAM_ID = "id";
    private static final String PARAM_TRAINING_TYPE = "trainingType";
    private static final String TRAINING_TYPE_NOT_FOUND_TEMPLATE = "Training type does not exist: %s";
    private static final String FIND_TRAINING_TYPE_QUERY = "FROM TrainingType tt WHERE tt.trainingTypeName = :trainingType";
    private static final String FIND_ALL_QUERY = """
            SELECT DISTINCT tr
            FROM Trainer tr
            LEFT JOIN FETCH tr.user u
            LEFT JOIN FETCH tr.specialization
            LEFT JOIN FETCH tr.trainees tn
            LEFT JOIN FETCH tn.user
            """;
    private static final String FIND_BY_USERNAME_QUERY = """
            SELECT DISTINCT tr
            FROM Trainer tr
            LEFT JOIN FETCH tr.user u
            LEFT JOIN FETCH tr.specialization
            LEFT JOIN FETCH tr.trainees tn
            LEFT JOIN FETCH tn.user
            WHERE u.username = :username
            """;
    private static final String FIND_BY_ID_QUERY = """
            SELECT DISTINCT tr
            FROM Trainer tr
            LEFT JOIN FETCH tr.user u
            LEFT JOIN FETCH tr.specialization
            LEFT JOIN FETCH tr.trainees tn
            LEFT JOIN FETCH tn.user
            WHERE tr.id = :id
            """;
    private static final String FIND_BY_USERNAMES_QUERY = """
            SELECT tr
            FROM Trainer tr
            JOIN FETCH tr.user u
            LEFT JOIN FETCH tr.specialization
            WHERE u.username IN :usernames
            """;
    private static final String FIND_UNASSIGNED_TRAINERS_QUERY = """
            SELECT tr
            FROM Trainer tr
            JOIN FETCH tr.user u
            LEFT JOIN FETCH tr.specialization
            WHERE tr NOT IN (
                SELECT t
                FROM Trainee tn
                JOIN tn.trainers t
                WHERE tn.user.username = :traineeUsername
            )
            AND u.active = true
            """;

    private final SessionFactory sessionFactory;

    public TrainerDaoImpl(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    @Override
    public Trainer create(Trainer trainer) {
        User user = trainer.getUser();

        LOG.debug("Creating trainer: {}", user.getUsername());

        Session session = sessionFactory.getCurrentSession();
        TrainerEntity entity = new TrainerEntity();

        entity.setUser(new UserEntity());
        PersistenceMapper.copyUser(user, entity.getUser());
        entity.setSpecialization(resolveTrainingType(session, trainer.getSpecialization()));
        session.persist(entity);

        return PersistenceMapper.toTrainerProfile(entity);
    }

    @Override
    public void update(Trainer trainer) {
        LOG.debug("Updating trainer id: {}", trainer.getId());

        Session session = sessionFactory.getCurrentSession();
        TrainerEntity existing = session.getReference(TrainerEntity.class, trainer.getId());

        PersistenceMapper.copyUser(trainer.getUser(), existing.getUser());
        existing.setSpecialization(resolveTrainingType(session, trainer.getSpecialization()));
    }

    @Override
    public Optional<Trainer> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }

        return sessionFactory.getCurrentSession()
                .createQuery(FIND_BY_ID_QUERY, TrainerEntity.class)
                .setParameter(PARAM_ID, id)
                .uniqueResultOptional()
                .map(PersistenceMapper::toTrainerProfile);
    }

    @Override
    public Optional<Trainer> findByUsername(String username) {
        if (username == null) {
            return Optional.empty();
        }

        return sessionFactory.getCurrentSession()
                .createQuery(FIND_BY_USERNAME_QUERY, TrainerEntity.class)
                .setParameter(PARAM_USERNAME, username)
                .uniqueResultOptional()
                .map(PersistenceMapper::toTrainerProfile);
    }

    @Override
    public List<Trainer> findAll() {
        return sessionFactory.getCurrentSession()
                .createQuery(FIND_ALL_QUERY, TrainerEntity.class)
                .getResultList()
                .stream()
                .map(PersistenceMapper::toTrainerProfile)
                .toList();
    }

    @Override
    public List<Trainer> findByUsernames(Collection<String> usernames) {
        if (usernames == null || usernames.isEmpty()) {
            return List.of();
        }

        return sessionFactory.getCurrentSession()
                .createQuery(FIND_BY_USERNAMES_QUERY, TrainerEntity.class)
                .setParameter(PARAM_USERNAMES, usernames)
                .getResultList()
                .stream()
                .map(PersistenceMapper::toTrainerReference)
                .toList();
    }

    @Override
    public List<Trainer> findUnassignedTrainersByTraineeUsername(String traineeUsername) {
        LOG.debug("Finding unassigned trainers for trainee: {}", traineeUsername);

        return sessionFactory.getCurrentSession()
                .createQuery(FIND_UNASSIGNED_TRAINERS_QUERY, TrainerEntity.class)
                .setParameter(PARAM_TRAINEE_USERNAME, traineeUsername)
                .getResultList()
                .stream()
                .map(PersistenceMapper::toTrainerReference)
                .toList();
    }

    private TrainingTypeEntity resolveTrainingType(Session session, TrainingType type) {
        return session.createQuery(FIND_TRAINING_TYPE_QUERY, TrainingTypeEntity.class)
                .setParameter(PARAM_TRAINING_TYPE, type)
                .uniqueResultOptional()
                .orElseThrow(() -> new ResourceNotFoundException(TRAINING_TYPE_NOT_FOUND_TEMPLATE.formatted(type)));
    }
}
