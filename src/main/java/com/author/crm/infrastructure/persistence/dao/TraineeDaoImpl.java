package com.author.crm.infrastructure.persistence.dao;

import com.author.crm.domain.dao.TraineeDao;
import com.author.crm.domain.model.Trainee;
import com.author.crm.domain.model.User;
import com.author.crm.infrastructure.persistence.entity.TraineeEntity;
import com.author.crm.infrastructure.persistence.entity.TrainerEntity;
import com.author.crm.infrastructure.persistence.entity.UserEntity;
import com.author.crm.infrastructure.persistence.mapper.PersistenceMapper;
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
    private static final String FIND_ALL_QUERY = """
            SELECT DISTINCT tn
            FROM Trainee tn
            LEFT JOIN FETCH tn.user u
            LEFT JOIN FETCH tn.trainers tr
            LEFT JOIN FETCH tr.user
            LEFT JOIN FETCH tr.specialization
            """;
    private static final String FIND_BY_USERNAME_QUERY = """
            SELECT DISTINCT tn
            FROM Trainee tn
            LEFT JOIN FETCH tn.user u
            LEFT JOIN FETCH tn.trainers tr
            LEFT JOIN FETCH tr.user
            LEFT JOIN FETCH tr.specialization
            WHERE u.username = :username
            """;
    private static final String FIND_BY_ID_QUERY = """
            SELECT DISTINCT tn
            FROM Trainee tn
            LEFT JOIN FETCH tn.user u
            LEFT JOIN FETCH tn.trainers tr
            LEFT JOIN FETCH tr.user
            LEFT JOIN FETCH tr.specialization
            WHERE tn.id = :id
            """;
    private static final String FIND_FOR_DELETE_BY_USERNAME_QUERY = """
            SELECT tn
            FROM Trainee tn
            JOIN tn.user u
            WHERE u.username = :username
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
        if (id == null) {
            return false;
        }
        TraineeEntity traineeEntity = sessionFactory.getCurrentSession().find(TraineeEntity.class, id);

        return delete(traineeEntity);
    }

    @Override
    public boolean deleteByUsername(String username) {
        if (username == null) {
            return false;
        }
        TraineeEntity traineeEntity = sessionFactory.getCurrentSession()
                .createQuery(FIND_FOR_DELETE_BY_USERNAME_QUERY, TraineeEntity.class)
                .setParameter(PARAM_USERNAME, username)
                .uniqueResultOptional()
                .orElse(null);

        return delete(traineeEntity);
    }

    @Override
    public Optional<Trainee> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }

        return sessionFactory.getCurrentSession()
                .createQuery(FIND_BY_ID_QUERY, TraineeEntity.class)
                .setParameter(PARAM_ID, id)
                .uniqueResultOptional()
                .map(PersistenceMapper::toTraineeProfile);
    }

    @Override
    public Optional<Trainee> findByUsername(String username) {
        if (username == null) {
            return Optional.empty();
        }

        return findEntityByUsername(sessionFactory.getCurrentSession(), username)
                .map(PersistenceMapper::toTraineeProfile);
    }

    @Override
    public List<Trainee> findAll() {
        return sessionFactory.getCurrentSession()
                .createQuery(FIND_ALL_QUERY, TraineeEntity.class)
                .getResultList()
                .stream()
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

    private void setTrainers(Session session, Trainee trainee, TraineeEntity entity) {
        Set<TrainerEntity> desired = trainee.getTrainers().stream()
                .map(trainer -> session.getReference(TrainerEntity.class, trainer.getId()))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        entity.getTrainers().retainAll(desired);
        entity.getTrainers().addAll(desired);
    }
}
