package com.author.crm.dao;

import com.author.crm.domain.model.User;
import com.author.crm.domain.model.UserRole;
import com.author.crm.domain.model.UserWithRole;
import com.author.crm.infrastructure.persistence.dao.UserDaoImpl;
import com.author.crm.infrastructure.persistence.entity.UserEntity;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.query.Query;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserDaoTest {
    private static final String FIRST_NAME = "Test";
    private static final String LAST_NAME = "User";
    private static final String USERNAME = "Test.User";
    private static final String PASSWORD = "secret";
    private static final String USERNAME_PARAMETER = "username";
    private static final String TRAINEE_QUERY_FRAGMENT = "FROM Trainee trainee";
    private static final String TRAINER_QUERY_FRAGMENT = "FROM Trainer trainer";
    private static final String USER_WITH_ROLES_QUERY_FRAGMENT = "LEFT JOIN Trainee";
    private static final long USER_ID = 1L;
    private static final long TRAINEE_PROFILE_ID = 10L;
    private static final long TRAINER_PROFILE_ID = 20L;
    private static final long MISSING_USER_ID = 2L;
    private static final long MATCHING_USER_COUNT = 1L;
    private static final long ZERO_USER_COUNT = 0L;

    @Mock
    private SessionFactory sessionFactory;
    @Mock
    private Session session;
    @Mock
    private Query<UserEntity> query;
    @Mock
    private Query<Object[]> objectArrayQuery;
    @Mock
    private Query<Long> countQuery;

    @InjectMocks
    private UserDaoImpl dao;

    @Test
    void persistsNewUser() {
        User user = new User(FIRST_NAME, LAST_NAME, USERNAME, PASSWORD, true);
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        doAnswer(invocation -> {
            UserEntity entity = invocation.getArgument(0);
            entity.setId(USER_ID);
            return null;
        }).when(session).persist(any(UserEntity.class));

        User created = dao.create(user);

        ArgumentCaptor<UserEntity> persisted = ArgumentCaptor.forClass(UserEntity.class);
        verify(session).persist(persisted.capture());
        assertSame(user, created);
        assertEquals(USER_ID, created.getId());
        assertEquals(FIRST_NAME, persisted.getValue().getFirstName());
        assertEquals(LAST_NAME, persisted.getValue().getLastName());
        assertEquals(USERNAME, persisted.getValue().getUsername());
        assertEquals(PASSWORD, persisted.getValue().getPassword());
        assertTrue(persisted.getValue().getActive());
    }

    @Test
    void findsUserById() {
        UserEntity entity = storedUser();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.find(UserEntity.class, USER_ID)).thenReturn(entity);

        Optional<User> result = dao.findById(USER_ID);
        Optional<User> missing = dao.findById(MISSING_USER_ID);
        Optional<User> noInput = dao.findById(null);

        assertEquals(USERNAME, result.orElseThrow().getUsername());
        assertTrue(missing.isEmpty());
        assertTrue(noInput.isEmpty());
    }

    @Test
    void findByUsernameBindsParameter() {
        UserEntity entity = storedUser();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(anyString(), eq(UserEntity.class))).thenReturn(query);
        when(query.setParameter(USERNAME_PARAMETER, USERNAME)).thenReturn(query);
        when(query.uniqueResultOptional())
                .thenReturn(Optional.of(entity))
                .thenReturn(Optional.empty());

        Optional<User> result = dao.findByUsername(USERNAME);
        Optional<User> missing = dao.findByUsername(USERNAME);
        Optional<User> noInput = dao.findByUsername(null);

        assertEquals(USERNAME, result.orElseThrow().getUsername());
        assertTrue(missing.isEmpty());
        assertTrue(noInput.isEmpty());
    }

    @Test
    void returnsQueryResults() {
        UserEntity entity = storedUser();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(anyString(), eq(UserEntity.class))).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of(entity));

        List<User> results = dao.findAll();

        assertEquals(List.of(USERNAME), results.stream().map(User::getUsername).toList());
    }

    @Test
    void updatesManagedUserReference() {
        User user = new User(USER_ID, FIRST_NAME, LAST_NAME, USERNAME, PASSWORD, false);
        UserEntity existing = storedUser();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.getReference(UserEntity.class, USER_ID)).thenReturn(existing);

        User result = dao.update(user);

        verify(session).getReference(UserEntity.class, USER_ID);
        assertEquals(FIRST_NAME, existing.getFirstName());
        assertEquals(LAST_NAME, existing.getLastName());
        assertEquals(PASSWORD, existing.getPassword());
        assertFalse(existing.getActive());
        assertEquals(FIRST_NAME, result.getFirstName());
        assertFalse(result.isActive());
        assertEquals(USERNAME, result.getUsername());
    }

    @Test
    void checksWhetherUsernameExists() {
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(anyString(), eq(Long.class))).thenReturn(countQuery);
        when(countQuery.setParameter(USERNAME_PARAMETER, USERNAME)).thenReturn(countQuery);
        when(countQuery.getSingleResult()).thenReturn(MATCHING_USER_COUNT, ZERO_USER_COUNT);

        boolean exists = dao.existsByUsername(USERNAME);
        boolean missing = dao.existsByUsername(USERNAME);
        boolean nullExists = dao.existsByUsername(null);

        assertTrue(exists);
        assertFalse(missing);
        assertFalse(nullExists);
    }

    @Test
    void looksUpUsersWithTheRequestedProfileType() {
        UserEntity user = storedUser();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(anyString(), eq(UserEntity.class))).thenReturn(query);
        when(query.setParameter(USERNAME_PARAMETER, USERNAME)).thenReturn(query);
        when(query.uniqueResultOptional()).thenReturn(Optional.of(user));

        Optional<User> traineeUser = dao.findTraineeUserByUsername(USERNAME);
        Optional<User> trainerUser = dao.findTrainerUserByUsername(USERNAME);

        verify(session).createQuery(contains(TRAINEE_QUERY_FRAGMENT), eq(UserEntity.class));
        verify(session).createQuery(contains(TRAINER_QUERY_FRAGMENT), eq(UserEntity.class));
        assertEquals(USERNAME, traineeUser.orElseThrow().getUsername());
        assertEquals(USERNAME, trainerUser.orElseThrow().getUsername());
    }

    @Test
    void findsUserWithRoleInSingleQuery() {
        UserEntity user = storedUser();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(contains(USER_WITH_ROLES_QUERY_FRAGMENT), eq(Object[].class)))
                .thenReturn(objectArrayQuery);
        when(objectArrayQuery.setParameter(USERNAME_PARAMETER, USERNAME)).thenReturn(objectArrayQuery);
        when(objectArrayQuery.uniqueResultOptional())
                .thenReturn(Optional.of(new Object[]{user, TRAINEE_PROFILE_ID, null}))
                .thenReturn(Optional.of(new Object[]{user, null, TRAINER_PROFILE_ID}))
                .thenReturn(Optional.empty());

        Optional<UserWithRole> traineeResult = dao.findUserWithRoleByUsername(USERNAME);
        Optional<UserWithRole> trainerResult = dao.findUserWithRoleByUsername(USERNAME);
        Optional<UserWithRole> missingResult = dao.findUserWithRoleByUsername(USERNAME);
        Optional<UserWithRole> nullResult = dao.findUserWithRoleByUsername(null);

        assertEquals(USERNAME, traineeResult.orElseThrow().user().getUsername());
        assertEquals(UserRole.TRAINEE, traineeResult.orElseThrow().role());
        assertEquals(UserRole.TRAINER, trainerResult.orElseThrow().role());
        assertTrue(missingResult.isEmpty());
        assertTrue(nullResult.isEmpty());
    }

    private static UserEntity storedUser() {
        UserEntity entity = new UserEntity();
        entity.setId(USER_ID);
        entity.setUsername(USERNAME);
        return entity;
    }
}
