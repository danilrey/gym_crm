package com.author.crm.dao;

import com.author.crm.infrastructure.dao.TraineeDaoImpl;
import com.author.crm.infrastructure.entity.TraineeEntity;
import com.author.crm.infrastructure.entity.UserEntity;
import com.author.crm.model.Trainee;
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
class TraineeDaoTest {
    private static final String USERNAME_PARAMETER = "username";
    private static final String USERNAME = "Test.User";
    private static final String ADDRESS = "Main Street";
    private static final String UPDATED_FIRST_NAME = "Updated";
    private static final String UPDATED_ADDRESS = "New address";
    private static final long TRAINEE_ID = 1L;
    private static final long MISSING_TRAINEE_ID = 2L;

    @Mock
    private SessionFactory sessionFactory;
    @Mock
    private Session session;
    @Mock
    private Query<TraineeEntity> query;

    @InjectMocks
    private TraineeDaoImpl dao;

    @Test
    void persistsNewTrainee() {
        Trainee trainee = new Trainee();
        trainee.getUser().setUsername(USERNAME);
        trainee.setAddress(ADDRESS);
        when(sessionFactory.getCurrentSession()).thenReturn(session);

        Trainee created = dao.create(trainee);

        ArgumentCaptor<TraineeEntity> persisted = ArgumentCaptor.forClass(TraineeEntity.class);
        verify(session).persist(persisted.capture());
        assertEquals(USERNAME, persisted.getValue().getUser().getUsername());
        assertEquals(ADDRESS, persisted.getValue().getAddress());
        assertEquals(USERNAME, created.getUser().getUsername());
        assertEquals(ADDRESS, created.getAddress());
    }

    @Test
    void findsTraineeById() {
        TraineeEntity entity = storedTrainee();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(anyString(), eq(TraineeEntity.class))).thenReturn(query);
        when(query.setParameter(anyString(), any())).thenReturn(query);
        when(query.uniqueResultOptional())
                .thenReturn(Optional.of(entity))
                .thenReturn(Optional.of(entity))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.empty());

        Optional<Trainee> result = dao.findById(TRAINEE_ID);
        Optional<Trainee> missing = dao.findById(MISSING_TRAINEE_ID);
        Optional<Trainee> noInput = dao.findById(null);

        assertEquals(USERNAME, result.orElseThrow().getUser().getUsername());
        assertTrue(missing.isEmpty());
        assertTrue(noInput.isEmpty());
    }

    @Test
    void findByUsernameBindsParameter() {
        TraineeEntity entity = storedTrainee();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(anyString(), eq(TraineeEntity.class))).thenReturn(query);
        when(query.setParameter(anyString(), any())).thenReturn(query);
        when(query.uniqueResultOptional())
                .thenReturn(Optional.of(entity))
                .thenReturn(Optional.of(entity))
                .thenReturn(Optional.empty());

        Optional<Trainee> result = dao.findByUsername(USERNAME);
        Optional<Trainee> missing = dao.findByUsername(USERNAME);
        Optional<Trainee> noInput = dao.findByUsername(null);

        assertEquals(USERNAME, result.orElseThrow().getUser().getUsername());
        assertTrue(missing.isEmpty());
        assertTrue(noInput.isEmpty());
        verify(query, atLeastOnce()).setParameter(USERNAME_PARAMETER, USERNAME);
    }

    @Test
    void updatesManagedTrainee() {
        Trainee changes = new Trainee(TRAINEE_ID);
        changes.getUser().setFirstName(UPDATED_FIRST_NAME);
        changes.setAddress(UPDATED_ADDRESS);
        TraineeEntity stored = storedTrainee();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.getReference(TraineeEntity.class, TRAINEE_ID)).thenReturn(stored);

        dao.update(changes);

        assertEquals(UPDATED_FIRST_NAME, stored.getUser().getFirstName());
        assertEquals(UPDATED_ADDRESS, stored.getAddress());
        verify(session).getReference(TraineeEntity.class, TRAINEE_ID);
    }

    @Test
    void returnsQueryResults() {
        TraineeEntity entity = storedTrainee();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(anyString(), eq(TraineeEntity.class))).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of(entity));

        List<Trainee> results = dao.findAll();

        assertEquals(List.of(USERNAME), results.stream().map(t -> t.getUser().getUsername()).toList());
    }

    @Test
    void removesManagedTraineeByUsername() {
        TraineeEntity trainee = storedTrainee();
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.createQuery(anyString(), eq(TraineeEntity.class))).thenReturn(query);
        when(query.setParameter(USERNAME_PARAMETER, USERNAME)).thenReturn(query);
        when(query.uniqueResultOptional()).thenReturn(Optional.of(trainee));

        assertTrue(dao.deleteByUsername(USERNAME));

        verify(session).remove(trainee);
    }

    @Test
    void skipsDeletionWhenIdIsMissing() {
        when(sessionFactory.getCurrentSession()).thenReturn(session);

        boolean nullDeleted = dao.deleteById(null);
        boolean missingDeleted = dao.deleteById(MISSING_TRAINEE_ID);

        assertFalse(nullDeleted);
        assertFalse(missingDeleted);
        verify(session, never()).remove(any());
    }

    private static TraineeEntity storedTrainee() {
        UserEntity user = new UserEntity();
        TraineeEntity entity = new TraineeEntity();

        user.setUsername(USERNAME);
        entity.setUser(user);

        return entity;
    }
}
