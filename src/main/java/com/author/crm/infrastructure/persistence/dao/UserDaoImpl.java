package com.author.crm.infrastructure.persistence.dao;

import com.author.crm.infrastructure.persistence.mapper.PersistenceMapper;

import com.author.crm.domain.dao.UserDao;
import com.author.crm.infrastructure.persistence.entity.UserEntity;
import com.author.crm.domain.model.User;
import org.hibernate.SessionFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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

    public UserDaoImpl(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    @Override
    public User create(User user) {
        LOG.debug("Persisting user: {}", user.getUsername());

        UserEntity entity = new UserEntity();

        PersistenceMapper.copyUser(user, entity);
        sessionFactory.getCurrentSession().persist(entity);
        user.setId(entity.getId());

        return user;
    }

    @Override
    public User update(User user) {
        LOG.debug("Updating user: {}", user.getUsername());

        UserEntity existing = sessionFactory.getCurrentSession().getReference(UserEntity.class, user.getId());
        PersistenceMapper.copyUser(user, existing);

        return PersistenceMapper.toUser(existing);
    }

    @Override
    public Optional<User> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        UserEntity userEntity = sessionFactory.getCurrentSession().find(UserEntity.class, id);

        return Optional.ofNullable(userEntity)
                .map(PersistenceMapper::toUser);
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
        List<UserEntity> userEntities = sessionFactory.getCurrentSession().createQuery(FIND_ALL_QUERY, UserEntity.class).getResultList();

        return userEntities.stream()
                .map(PersistenceMapper::toUser)
                .toList();
    }

    private Optional<User> findUserByUsername(String query, String username) {
        if (username == null) {
            return Optional.empty();
        }

        Optional<UserEntity> userEntity = sessionFactory.getCurrentSession().createQuery(query, UserEntity.class)
                .setParameter(PARAM_USERNAME, username)
                .uniqueResultOptional();

        return userEntity
                .map(PersistenceMapper::toUser);
    }
}
