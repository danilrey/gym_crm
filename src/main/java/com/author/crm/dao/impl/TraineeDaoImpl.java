package com.author.crm.dao.impl;

import com.author.crm.dao.TraineeDao;
import com.author.crm.model.Trainee;
import com.author.crm.model.Trainer;
import com.author.crm.model.Training;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class TraineeDaoImpl implements TraineeDao {
    private static final Logger LOG = LoggerFactory.getLogger(TraineeDaoImpl.class);
    private static final String PARAM_USERNAME = "username";
    private static final String PARAM_TRAINEE_ID = "traineeId";
    private static final String FIND_TRAININGS_BY_TRAINEE_ID_QUERY = """
            FROM Training t
            WHERE t.trainee.id = :traineeId
            """;
    private static final String FIND_BY_USERNAME_QUERY = """
            SELECT tn
            FROM Trainee tn
            JOIN FETCH tn.user u
            LEFT JOIN FETCH tn.trainers tr
            LEFT JOIN FETCH tr.user
            WHERE u.username = :username
            """;
    private static final String FIND_ALL_QUERY = """
            SELECT tn
            FROM Trainee tn
            JOIN FETCH tn.user
            """;

    private final SessionFactory sessionFactory;

    @Autowired
    public TraineeDaoImpl(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    @Override
    public Trainee create(Trainee trainee) {
        LOG.debug("Creating trainee: {}", trainee != null ? trainee.getUsername() : null);
        sessionFactory.getCurrentSession().persist(trainee);

        return trainee;
    }

    @Override
    public boolean update(Trainee trainee) {
        if (trainee == null || (trainee.getId() == null && (trainee.getUser() == null || trainee.getUser().getId() == null))) {
            return false;
        }

        LOG.debug("Updating trainee id: {}", trainee.getId());
        Session session = sessionFactory.getCurrentSession();
        Trainee existing = trainee.getId() != null ? session.find(Trainee.class, trainee.getId()) : null;

        if (existing == null && trainee.getUsername() != null) {
            existing = findByUsername(trainee.getUsername()).orElse(null);
        }

        if (existing == null) {
            return false;
        }

        session.merge(trainee);

        return true;
    }

    @Override
    public boolean deleteById(Long id) {
        if (id == null) {
            return false;
        }

        Trainee trainee = sessionFactory.getCurrentSession().find(Trainee.class, id);

        if (trainee == null) {
            return false;
        }

        LOG.debug("Deleting trainee by id: {}", id);
        deleteTraineeEntity(trainee);

        return true;
    }

    @Override
    public boolean deleteByUsername(String username) {
        if (username == null) {
            return false;
        }
        Optional<Trainee> optional = findByUsername(username);

        if (optional.isEmpty()) {
            return false;
        }

        LOG.debug("Deleting trainee by username: {}", username);
        deleteTraineeEntity(optional.get());

        return true;
    }

    private void deleteTraineeEntity(Trainee trainee) {
        Session session = sessionFactory.getCurrentSession();
        List<Training> trainings = session.createQuery(
                FIND_TRAININGS_BY_TRAINEE_ID_QUERY, Training.class)
                .setParameter(PARAM_TRAINEE_ID, trainee.getId())
                .getResultList();

        for (Training t : trainings) {
            session.remove(t);
        }

        if (trainee.getTrainers() != null) {
            for (Trainer tr : trainee.getTrainers()) {
                if (tr.getTrainees() != null) {
                    tr.getTrainees().remove(trainee);
                }
            }

            trainee.getTrainers().clear();
        }

        session.remove(trainee);
    }

    @Override
    public Optional<Trainee> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }

        return Optional.ofNullable(sessionFactory.getCurrentSession().find(Trainee.class, id));
    }

    @Override
    public Optional<Trainee> findByUsername(String username) {
        if (username == null) {
            return Optional.empty();
        }

        return sessionFactory.getCurrentSession().createQuery(FIND_BY_USERNAME_QUERY, Trainee.class)
                .setParameter(PARAM_USERNAME, username)
                .uniqueResultOptional();
    }

    @Override
    public List<Trainee> findAll() {
        return sessionFactory.getCurrentSession().createQuery(FIND_ALL_QUERY, Trainee.class).getResultList();
    }
}
