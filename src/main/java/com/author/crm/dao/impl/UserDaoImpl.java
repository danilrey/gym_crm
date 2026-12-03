package com.author.crm.dao.impl;

import com.author.crm.dao.UserDao;
import com.author.crm.model.User;
import org.hibernate.SessionFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class UserDaoImpl implements UserDao {
    private static final Logger LOG = LoggerFactory.getLogger(UserDaoImpl.class);
    private static final String PARAM_USERNAME = "username";
    private static final String FIND_BY_USERNAME_QUERY = "FROM User u WHERE u.username = :username";
    private static final String FIND_TRAINEE_USER_BY_USERNAME_QUERY = """
            FROM User u
            WHERE u.username = :username
              AND EXISTS (
                  SELECT 1
                  FROM Trainee trainee
                  WHERE trainee.user = u
              )
            """;
    private static final String FIND_TRAINER_USER_BY_USERNAME_QUERY = """
            FROM User u
            WHERE u.username = :username
              AND EXISTS (
                  SELECT 1
                  FROM Trainer trainer
                  WHERE trainer.user = u
              )
            """;
    private static final String EXISTS_BY_USERNAME_QUERY = """
            SELECT count(u)
            FROM User u
            WHERE lower(u.username) = lower(:username)
            """;
    private static final String FIND_ALL_QUERY = "FROM User";

    private final SessionFactory sessionFactory;

    @Autowired
    public UserDaoImpl(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    @Override
    public User create(User user) {
        LOG.debug("Persisting user: {}", user != null ? user.getUsername() : null);
        sessionFactory.getCurrentSession().persist(user);

        return user;
    }

    @Override
    public User update(User user) {
        LOG.debug("Merging user: {}", user != null ? user.getUsername() : null);

        return sessionFactory.getCurrentSession().merge(user);
    }

    @Override
    public Optional<User> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }

        return Optional.ofNullable(sessionFactory.getCurrentSession().find(User.class, id));
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return findUserByUsername(FIND_BY_USERNAME_QUERY, username);
    }

    @Override
    public Optional<User> findTraineeUserByUsername(String username) {
        return findUserByUsername(FIND_TRAINEE_USER_BY_USERNAME_QUERY, username);
    }

    @Override
    public Optional<User> findTrainerUserByUsername(String username) {
        return findUserByUsername(FIND_TRAINER_USER_BY_USERNAME_QUERY, username);
    }

    private Optional<User> findUserByUsername(String query, String username) {
        if (username == null) {
            return Optional.empty();
        }

        return sessionFactory.getCurrentSession().createQuery(query, User.class)
                .setParameter(PARAM_USERNAME, username)
                .uniqueResultOptional();
    }

    @Override
    public boolean existsByUsername(String username) {
        if (username == null) {
            return false;
        }

        Long count = sessionFactory.getCurrentSession().createQuery(EXISTS_BY_USERNAME_QUERY, Long.class)
                .setParameter(PARAM_USERNAME, username)
                .getSingleResult();

        return count != null && count > 0;
    }

    @Override
    public List<User> findAll() {
        return sessionFactory.getCurrentSession().createQuery(FIND_ALL_QUERY, User.class).getResultList();
    }
}
