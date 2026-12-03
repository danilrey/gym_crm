package com.author.crm.dao.impl;

import com.author.crm.dao.TrainerDao;
import com.author.crm.model.Trainer;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class TrainerDaoImpl implements TrainerDao {
    private static final Logger LOG = LoggerFactory.getLogger(TrainerDaoImpl.class);
    private static final String PARAM_USERNAME = "username";
    private static final String PARAM_TRAINEE_USERNAME = "traineeUsername";
    private static final String FIND_BY_USERNAME_QUERY = """
            SELECT tr
            FROM Trainer tr
            JOIN FETCH tr.user u
            LEFT JOIN FETCH tr.specialization
            LEFT JOIN FETCH tr.trainees
            WHERE u.username = :username
            """;
    private static final String FIND_ALL_QUERY = """
            SELECT tr
            FROM Trainer tr
            JOIN FETCH tr.user
            LEFT JOIN FETCH tr.specialization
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

    @Autowired
    public TrainerDaoImpl(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    @Override
    public Trainer create(Trainer trainer) {
        LOG.debug("Creating trainer: {}", trainer != null ? trainer.getUsername() : null);
        sessionFactory.getCurrentSession().persist(trainer);

        return trainer;
    }

    @Override
    public boolean update(Trainer trainer) {
        if (trainer == null || (trainer.getId() == null && (trainer.getUser() == null || trainer.getUser().getId() == null))) {
            return false;
        }
        LOG.debug("Updating trainer id: {}", trainer.getId());
        Session session = sessionFactory.getCurrentSession();
        Trainer existing = trainer.getId() != null ? session.find(Trainer.class, trainer.getId()) : null;

        if (existing == null && trainer.getUsername() != null) {
            existing = findByUsername(trainer.getUsername()).orElse(null);
        }

        if (existing == null) {
            return false;
        }
        session.merge(trainer);

        return true;
    }

    @Override
    public Optional<Trainer> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }

        return Optional.ofNullable(sessionFactory.getCurrentSession().find(Trainer.class, id));
    }

    @Override
    public Optional<Trainer> findByUsername(String username) {
        if (username == null) {
            return Optional.empty();
        }

        return sessionFactory.getCurrentSession().createQuery(FIND_BY_USERNAME_QUERY, Trainer.class)
                .setParameter(PARAM_USERNAME, username)
                .uniqueResultOptional();
    }

    @Override
    public List<Trainer> findAll() {
        return sessionFactory.getCurrentSession().createQuery(FIND_ALL_QUERY, Trainer.class).getResultList();
    }

    @Override
    public List<Trainer> findUnassignedTrainersByTraineeUsername(String traineeUsername) {
        LOG.debug("Finding unassigned trainers for trainee: {}", traineeUsername);

        return sessionFactory.getCurrentSession().createQuery(FIND_UNASSIGNED_TRAINERS_QUERY, Trainer.class)
                .setParameter(PARAM_TRAINEE_USERNAME, traineeUsername)
                .getResultList();
    }
}
