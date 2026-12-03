package com.author.crm.dao;

import com.author.crm.dao.impl.UserDaoImpl;
import com.author.crm.model.User;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.query.Query;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
    private static final long USER_ID = 1L;
    private static final long MISSING_USER_ID = 2L;
    private static final long MATCHING_USER_COUNT = 1L;

    @Mock
    private SessionFactory sessionFactory;
    @Mock
    private Session session;
    @Mock
    private Query<User> query;
    @Mock
    private Query<Long> countQuery;

    @InjectMocks
    private UserDaoImpl dao;

    @Test
    void persistsNewUser() {
        User entity = new User(FIRST_NAME, LAST_NAME, USERNAME, PASSWORD, true);
        when(sessionFactory.getCurrentSession()).thenReturn(session);

        User created = dao.create(entity);

        assertSame(entity, created);
        verify(session).persist(entity);
    }

    @Test
    void findsUserById() {
        User entity = new User();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.find(User.class, USER_ID)).thenReturn(entity);

        Optional<User> result = dao.findById(USER_ID);
        Optional<User> missing = dao.findById(MISSING_USER_ID);
        Optional<User> noInput = dao.findById(null);

        assertSame(entity, result.orElseThrow());
        assertTrue(missing.isEmpty());
        assertTrue(noInput.isEmpty());
    }

    @Test
    void findByUsernameBindsParameter() {
        User entity = new User();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(anyString(), eq(User.class))).thenReturn(query);
        when(query.setParameter(USERNAME_PARAMETER, USERNAME)).thenReturn(query);
        when(query.uniqueResultOptional()).thenReturn(Optional.of(entity), Optional.empty());

        Optional<User> result = dao.findByUsername(USERNAME);
        Optional<User> missing = dao.findByUsername(USERNAME);
        Optional<User> noInput = dao.findByUsername(null);

        assertSame(entity, result.orElseThrow());
        assertTrue(missing.isEmpty());
        assertTrue(noInput.isEmpty());
    }

    @Test
    void returnsQueryResults() {
        User entity = new User();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(anyString(), eq(User.class))).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of(entity));

        List<User> results = dao.findAll();

        assertEquals(List.of(entity), results);
    }

    @Test
    void returnsMergedUser() {
        User user = new User();
        User merged = new User();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.merge(user)).thenReturn(merged);

        User result = dao.update(user);

        assertSame(merged, result);
    }

    @Test
    void checksWhetherUsernameExists() {
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(anyString(), eq(Long.class))).thenReturn(countQuery);
        when(countQuery.setParameter(USERNAME_PARAMETER, USERNAME)).thenReturn(countQuery);
        when(countQuery.getSingleResult()).thenReturn(MATCHING_USER_COUNT, 0L);

        boolean exists = dao.existsByUsername(USERNAME);
        boolean missing = dao.existsByUsername(USERNAME);
        boolean nullExists = dao.existsByUsername(null);

        assertTrue(exists);
        assertFalse(missing);
        assertFalse(nullExists);
    }

    @Test
    void looksUpUsersWithTheRequestedProfileType() {
        User user = new User();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(anyString(), eq(User.class))).thenReturn(query);
        when(query.setParameter(USERNAME_PARAMETER, USERNAME)).thenReturn(query);
        when(query.uniqueResultOptional()).thenReturn(Optional.of(user));

        Optional<User> traineeUser = dao.findTraineeUserByUsername(USERNAME);
        Optional<User> trainerUser = dao.findTrainerUserByUsername(USERNAME);

        assertSame(user, traineeUser.orElseThrow());
        assertSame(user, trainerUser.orElseThrow());
    }
}
