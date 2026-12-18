package com.author.crm.infrastructure.persistence.dao;

import com.author.crm.domain.dao.UserDao;
import com.author.crm.domain.model.User;
import com.author.crm.domain.model.UserRole;
import com.author.crm.domain.model.UserWithRole;
import com.author.crm.infrastructure.persistence.entity.UserEntity;
import com.author.crm.infrastructure.persistence.mapper.PersistenceMapper;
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
    private static final int USER_COLUMN_INDEX = 0;
    private static final int TRAINEE_ID_COLUMN_INDEX = 1;
    private static final int TRAINER_ID_COLUMN_INDEX = 2;
    private static final String FIND_BY_USERNAME_QUERY = "FROM User u WHERE u.username = :username";
    private static final String FIND_USER_WITH_ROLE_BY_USERNAME_QUERY = """
            SELECT u, tn.id, tr.id
            FROM User u
            LEFT JOIN Trainee tn ON tn.user = u
            LEFT JOIN Trainer tr ON tr.user = u
            WHERE u.username = :username
            """;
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
    public Optional<UserWithRole> findUserWithRoleByUsername(String username) {
        if (username == null) {
            return Optional.empty();
        }

        return sessionFactory.getCurrentSession()
                .createQuery(FIND_USER_WITH_ROLE_BY_USERNAME_QUERY, Object[].class)
                .setParameter(PARAM_USERNAME, username)
                .uniqueResultOptional()
                .map(UserDaoImpl::toUserWithRole);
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

    private static UserWithRole toUserWithRole(Object[] row) {
        User user = PersistenceMapper.toUser((UserEntity) row[USER_COLUMN_INDEX]);
        UserRole role = null;

        if (row[TRAINEE_ID_COLUMN_INDEX] != null) {
            role = UserRole.TRAINEE;
        } else if (row[TRAINER_ID_COLUMN_INDEX] != null) {
            role = UserRole.TRAINER;
        }

        return new UserWithRole(user, role);
    }
}
