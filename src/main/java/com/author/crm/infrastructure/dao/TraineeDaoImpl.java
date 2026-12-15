package com.author.crm.infrastructure.dao;

import com.author.crm.dao.TraineeDao;
import com.author.crm.infrastructure.entity.TraineeEntity;
import com.author.crm.infrastructure.entity.TrainerEntity;
import com.author.crm.infrastructure.entity.UserEntity;
import com.author.crm.model.Trainee;
import com.author.crm.model.User;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Repository
public class TraineeDaoImpl implements TraineeDao {
    private static final Logger LOG = LoggerFactory.getLogger(TraineeDaoImpl.class);
    private static final String PARAM_USERNAME = "username";
    private static final String PARAM_ID = "id";
    private static final String FIND_BY_USERNAME_QUERY = """
            SELECT DISTINCT tn
            FROM Trainee tn
            LEFT JOIN FETCH tn.user u
            LEFT JOIN FETCH tn.trainers tr
            LEFT JOIN FETCH tr.user
            LEFT JOIN FETCH tr.specialization
            WHERE u.username = :username
            """;
    private static final String FIND_WITH_TRAINERS_QUERY = """
            SELECT DISTINCT tn
            FROM Trainee tn
            LEFT JOIN FETCH tn.user
            LEFT JOIN FETCH tn.trainers tr
            LEFT JOIN FETCH tr.user
            LEFT JOIN FETCH tr.specialization
            WHERE tn.id = :id
            """;
    private static final String FIND_WITH_TRAININGS_QUERY = """
            SELECT DISTINCT tn
            FROM Trainee tn
            LEFT JOIN FETCH tn.user
            LEFT JOIN FETCH tn.trainings training
            LEFT JOIN FETCH training.trainee trainingTrainee
            LEFT JOIN FETCH trainingTrainee.user
            LEFT JOIN FETCH training.trainer trainingTrainer
            LEFT JOIN FETCH trainingTrainer.user
            LEFT JOIN FETCH trainingTrainer.specialization
            LEFT JOIN FETCH training.type
            WHERE tn.id = :id
            """;
    private static final String FIND_ALL_WITH_TRAINERS_QUERY = """
            SELECT DISTINCT tn
            FROM Trainee tn
            LEFT JOIN FETCH tn.user
            LEFT JOIN FETCH tn.trainers tr
            LEFT JOIN FETCH tr.user
            LEFT JOIN FETCH tr.specialization
            """;
    private static final String FIND_ALL_WITH_TRAININGS_QUERY = """
            SELECT DISTINCT tn
            FROM Trainee tn
            LEFT JOIN FETCH tn.user
            LEFT JOIN FETCH tn.trainings training
            LEFT JOIN FETCH training.trainee trainingTrainee
            LEFT JOIN FETCH trainingTrainee.user
            LEFT JOIN FETCH training.trainer trainingTrainer
            LEFT JOIN FETCH trainingTrainer.user
            LEFT JOIN FETCH trainingTrainer.specialization
            LEFT JOIN FETCH training.type
            """;

    private final SessionFactory sessionFactory;

    public TraineeDaoImpl(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    @Override
    public Trainee create(Trainee trainee) {
        User user = trainee.getUser();

        LOG.debug("Creating trainee: {}", user.getUsername());

        Session session = sessionFactory.getCurrentSession();
        TraineeEntity entity = new TraineeEntity();

        entity.setUser(new UserEntity());
        PersistenceMapper.copyUser(user, entity.getUser());
        entity.setDateOfBirth(trainee.getDateOfBirth());
        entity.setAddress(trainee.getAddress());
        setTrainers(session, trainee, entity);
        session.persist(entity);

        return PersistenceMapper.toTraineeProfile(entity);
    }

    @Override
    public void update(Trainee trainee) {
        LOG.debug("Updating trainee id: {}", trainee.getId());

        Session session = sessionFactory.getCurrentSession();
        TraineeEntity existing = session.getReference(TraineeEntity.class, trainee.getId());

        PersistenceMapper.copyUser(trainee.getUser(), existing.getUser());
        existing.setDateOfBirth(trainee.getDateOfBirth());
        existing.setAddress(trainee.getAddress());
        setTrainers(session, trainee, existing);
    }

    @Override
    public boolean deleteById(Long id) {
        TraineeEntity traineeEntity = sessionFactory.getCurrentSession().find(TraineeEntity.class, id);

        return id != null && delete(traineeEntity);
    }

    @Override
    public boolean deleteByUsername(String username) {
        TraineeEntity traineeEntity = findEntityByUsername(sessionFactory.getCurrentSession(), username).orElse(null);

        return username != null && delete(traineeEntity);
    }

    @Override
    public Optional<Trainee> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        Session session = sessionFactory.getCurrentSession();
        Optional<TraineeEntity> trainee = session.createQuery(FIND_WITH_TRAINERS_QUERY, TraineeEntity.class)
                .setParameter(PARAM_ID, id)
                .uniqueResultOptional();

        if (trainee.isEmpty()) {
            return Optional.empty();
        }
        loadTrainings(session, id);

        return trainee.map(PersistenceMapper::toTraineeProfile);
    }

    @Override
    public Optional<Trainee> findByUsername(String username) {
        if (username == null) {
            return Optional.empty();
        }

        Session session = sessionFactory.getCurrentSession();
        TraineeEntity entity = findEntityByUsername(session, username).orElse(null);

        if (entity == null) {
            return Optional.empty();
        }
        loadTrainings(session, entity.getId());

        return Optional.of(PersistenceMapper.toTraineeProfile(entity));
    }

    @Override
    public List<Trainee> findAll() {
        Session session = sessionFactory.getCurrentSession();
        session.createQuery(FIND_ALL_WITH_TRAINERS_QUERY, TraineeEntity.class).getResultList();

        List<TraineeEntity> traineeEntities = session.createQuery(FIND_ALL_WITH_TRAININGS_QUERY, TraineeEntity.class).getResultList();

        return traineeEntities.stream()
                .map(PersistenceMapper::toTraineeProfile)
                .toList();
    }

    private boolean delete(TraineeEntity entity) {
        if (entity == null) {
            return false;
        }
        sessionFactory.getCurrentSession().remove(entity);

        return true;
    }

    private Optional<TraineeEntity> findEntityByUsername(Session session, String username) {
        return session.createQuery(FIND_BY_USERNAME_QUERY, TraineeEntity.class)
                .setParameter(PARAM_USERNAME, username)
                .uniqueResultOptional();
    }

    private void loadTrainings(Session session, Long traineeId) {
        session.createQuery(FIND_WITH_TRAININGS_QUERY, TraineeEntity.class)
                .setParameter(PARAM_ID, traineeId)
                .uniqueResultOptional();
    }

    private void setTrainers(Session session, Trainee trainee, TraineeEntity entity) {
        Set<TrainerEntity> desired = trainee.getTrainers().stream()
                .map(trainer -> session.getReference(TrainerEntity.class, trainer.getId()))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        entity.getTrainers().retainAll(desired);
        entity.getTrainers().addAll(desired);
    }
}
