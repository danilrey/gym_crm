package com.author.crm.service;

import com.author.crm.dao.TraineeDao;
import com.author.crm.dao.TrainerDao;
import com.author.crm.dao.UserDao;
import com.author.crm.exception.AuthenticationException;
import com.author.crm.exception.ValidationException;
import com.author.crm.model.Trainee;
import com.author.crm.model.Trainer;
import com.author.crm.model.TrainingType;
import com.author.crm.service.impl.TraineeServiceImpl;
import com.author.crm.service.impl.UsernameGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TraineeServiceTest {
    private static final String FIRST_NAME = "John";
    private static final String LAST_NAME = "Smith";
    private static final String USERNAME = "John.Smith";
    private static final String COLLIDING_FIRST_NAME = "Alice";
    private static final String COLLIDING_LAST_NAME = "Cooper";
    private static final String COLLIDING_TRAINER_USERNAME = "Alice.Cooper";
    private static final String EXPECTED_COLLISION_USERNAME = "Alice.Cooper1";
    private static final String EXISTING_FIRST_NAME = "Bob";
    private static final String EXISTING_LAST_NAME = "Brown";
    private static final String NOT_FOUND_MESSAGE = "Trainee not found: 999";
    private static final String DEFAULT_PASSWORD = "password";
    private static final String UNKNOWN_USERNAME = "Unknown";
    private static final String PASSWORD_CHANGE_FIRST_NAME = "Jane";
    private static final String PASSWORD_CHANGE_LAST_NAME = "Doe";
    private static final String OLD_PASSWORD = "oldSecret";
    private static final String PASSWORD_CHANGE_USERNAME = "Jane.Doe";
    private static final String NEW_PASSWORD = "newSecret123";
    private static final String WRONG_OLD_PASSWORD = "wrongSecret";
    private static final String ACTIVE_FIRST_NAME = "Active";
    private static final String ACTIVE_LAST_NAME = "Trainee";
    private static final String ACTIVE_USERNAME = "Active.Trainee";
    private static final String PROFILE_LAST_NAME = "User";
    private static final String TRAINEE_USERNAME = "Trainee.User";
    private static final String ASSIGNED_TRAINER_FIRST_NAME = "Trainer";
    private static final String ASSIGNED_TRAINER_LAST_NAME = "One";
    private static final String ASSIGNED_TRAINER_USERNAME = "Trainer.One";
    private static final String ASSIGNED_TRAINER_PASSWORD = "pass";
    private static final String YOGA_TYPE = "Yoga";
    private static final String LOGIN_FIRST_NAME = "Test";
    private static final String LOGIN_PASSWORD = "password123";
    private static final String LOGIN_USERNAME = "Test.User";
    private static final String WRONG_LOGIN_PASSWORD = "badpass";
    private static final String EMPTY_NAME = "";
    private static final String DEFAULT_ADDRESS = "Address";
    private static final LocalDate DATE_OF_BIRTH = LocalDate.of(1990, 1, 1);
    private static final int EXPECTED_TRAINER_COUNT = 1;
    private static final int GENERATED_PASSWORD_LENGTH = 10;
    private static final long PROFILE_ID = 1L;
    private static final long MISSING_TRAINEE_ID = 999L;

    @Mock
    private TraineeDao traineeDao;
    @Mock
    private TrainerDao trainerDao;
    @Mock
    private UserDao userDao;
    private TraineeServiceImpl traineeService;

    @BeforeEach
    void setUp() {
        traineeService = new TraineeServiceImpl(traineeDao, trainerDao, new UsernameGenerator(userDao));
    }

    @Test
    void createsTraineeWithCredentialsAndDelegatesToDao() {
        mockDefaultCreation();
        Trainee trainee = trainee(FIRST_NAME, LAST_NAME);

        Trainee created = traineeService.create(trainee);

        assertSame(trainee, created);
        assertEquals(USERNAME, trainee.getUsername());
        assertEquals(GENERATED_PASSWORD_LENGTH, trainee.getPassword().length());
        verify(traineeDao).create(trainee);
    }

    @Test
    void addsTrainerToTraineeOnlyWhenNotAlreadyAssigned() {
        Trainee trainee = trainee(FIRST_NAME, LAST_NAME);
        Trainer trainer = new Trainer();

        traineeService.addTrainerIfMissing(trainee, trainer);
        traineeService.addTrainerIfMissing(trainee, trainer);

        assertEquals(List.of(trainer), trainee.getTrainers());
        verify(traineeDao, times(1)).update(trainee);
    }

    @Test
    void avoidsCollisionWithExistingTrainerUsername() {
        mockDefaultCreation();
        when(userDao.existsByUsername(COLLIDING_TRAINER_USERNAME)).thenReturn(true);

        Trainee trainee = traineeService.create(trainee(COLLIDING_FIRST_NAME, COLLIDING_LAST_NAME));

        assertEquals(EXPECTED_COLLISION_USERNAME, trainee.getUsername());
        verify(userDao).existsByUsername(COLLIDING_TRAINER_USERNAME);
        verify(userDao).existsByUsername(EXPECTED_COLLISION_USERNAME);
    }

    @Test
    void delegatesUpdateDeleteSelectAndSelectAll() {
        Trainee trainee = traineeWithId(PROFILE_ID, EXISTING_FIRST_NAME, EXISTING_LAST_NAME);
        when(traineeDao.update(any(Trainee.class))).thenReturn(true);
        when(traineeDao.findById(PROFILE_ID)).thenReturn(Optional.of(trainee));
        when(traineeDao.findAll()).thenReturn(List.of(trainee));
        when(traineeDao.deleteById(PROFILE_ID)).thenReturn(true);

        Trainee updated = traineeService.update(trainee);
        traineeService.delete(PROFILE_ID);
        Trainee selected = traineeService.select(PROFILE_ID);
        List<Trainee> results = traineeService.selectAll();

        assertSame(trainee, updated);
        assertSame(trainee, selected);
        assertEquals(List.of(trainee), results);
        verify(traineeDao).update(trainee);
        verify(traineeDao).deleteById(PROFILE_ID);
        verify(traineeDao, times(2)).findById(PROFILE_ID);
        verify(traineeDao, atLeastOnce()).findAll();
    }

    @Test
    void throwsExceptionWhenSelectingNonExistentTrainee() {
        when(traineeDao.findById(MISSING_TRAINEE_ID)).thenReturn(Optional.empty());

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class, () -> traineeService.select(MISSING_TRAINEE_ID)
        );

        assertEquals(NOT_FOUND_MESSAGE, exception.getMessage());
    }

    @Test
    void returnsEmptyListWhenDaoHasNoTrainees() {
        when(traineeDao.findAll()).thenReturn(List.of());

        List<Trainee> results = traineeService.selectAll();

        assertTrue(results.isEmpty());
        verify(traineeDao).findAll();
    }

    @Test
    void deleteByUsernameSuccessfully() {
        when(traineeDao.deleteByUsername(USERNAME)).thenReturn(true);

        traineeService.deleteByUsername(USERNAME);

        verify(traineeDao).deleteByUsername(USERNAME);
    }

    @Test
    void deleteByUsernameThrowsWhenNotFound() {
        when(traineeDao.deleteByUsername(UNKNOWN_USERNAME)).thenReturn(false);

        assertThrows(IllegalArgumentException.class, () -> traineeService.deleteByUsername(UNKNOWN_USERNAME));
    }

    @Test
    void changePasswordSuccessfully() {
        Trainee trainee = traineeWithId(PROFILE_ID, PASSWORD_CHANGE_FIRST_NAME, PASSWORD_CHANGE_LAST_NAME);
        trainee.setPassword(OLD_PASSWORD);
        when(traineeDao.findByUsername(PASSWORD_CHANGE_USERNAME)).thenReturn(Optional.of(trainee));

        boolean changed = traineeService.changePassword(PASSWORD_CHANGE_USERNAME, OLD_PASSWORD, NEW_PASSWORD);

        assertTrue(changed);
        assertEquals(NEW_PASSWORD, trainee.getPassword());
        verify(traineeDao).update(trainee);
    }

    @Test
    void changePasswordThrowsWhenOldPasswordDoesNotMatch() {
        Trainee trainee = traineeWithId(PROFILE_ID, PASSWORD_CHANGE_FIRST_NAME, PASSWORD_CHANGE_LAST_NAME);
        trainee.setPassword(OLD_PASSWORD);
        when(traineeDao.findByUsername(PASSWORD_CHANGE_USERNAME)).thenReturn(Optional.of(trainee));

        assertThrows(AuthenticationException.class, () ->
                traineeService.changePassword(PASSWORD_CHANGE_USERNAME, WRONG_OLD_PASSWORD, NEW_PASSWORD));
    }

    @Test
    void activateDeactivateTogglesActiveStatus() {
        Trainee trainee = traineeWithId(PROFILE_ID, ACTIVE_FIRST_NAME, ACTIVE_LAST_NAME);
        trainee.setActive(true);
        when(traineeDao.findByUsername(ACTIVE_USERNAME)).thenReturn(Optional.of(trainee));

        boolean deactivated = traineeService.activateDeactivate(ACTIVE_USERNAME, false);

        assertTrue(deactivated);
        assertFalse(trainee.isActive());

        assertThrows(IllegalStateException.class, () ->
                traineeService.activateDeactivate(ACTIVE_USERNAME, false));
    }

    @Test
    void updateTraineeTrainersListUpdatesRelations() {
        Trainee trainee = traineeWithId(PROFILE_ID, ACTIVE_LAST_NAME, PROFILE_LAST_NAME);
        when(traineeDao.findByUsername(TRAINEE_USERNAME)).thenReturn(Optional.of(trainee));

        Trainer trainer1 = new Trainer(PROFILE_ID, ASSIGNED_TRAINER_FIRST_NAME, ASSIGNED_TRAINER_LAST_NAME, ASSIGNED_TRAINER_USERNAME, ASSIGNED_TRAINER_PASSWORD, true, new TrainingType(YOGA_TYPE));
        when(trainerDao.findByUsername(ASSIGNED_TRAINER_USERNAME)).thenReturn(Optional.of(trainer1));

        List<Trainer> updated = traineeService.updateTraineeTrainersList(TRAINEE_USERNAME, List.of(ASSIGNED_TRAINER_USERNAME));

        assertEquals(EXPECTED_TRAINER_COUNT, updated.size());
        assertEquals(ASSIGNED_TRAINER_USERNAME, updated.get(0).getUsername());
        verify(traineeDao).update(trainee);
    }

    @Test
    void matchCredentialsVerifiesPassword() {
        Trainee trainee = traineeWithId(PROFILE_ID, LOGIN_FIRST_NAME, PROFILE_LAST_NAME);
        trainee.setPassword(LOGIN_PASSWORD);
        when(traineeDao.findByUsername(LOGIN_USERNAME)).thenReturn(Optional.of(trainee));

        boolean matches = traineeService.matchCredentials(LOGIN_USERNAME, LOGIN_PASSWORD);
        boolean wrongPasswordMatches = traineeService.matchCredentials(LOGIN_USERNAME, WRONG_LOGIN_PASSWORD);
        boolean nullUsernameMatches = traineeService.matchCredentials(null, LOGIN_PASSWORD);

        assertTrue(matches);
        assertFalse(wrongPasswordMatches);
        assertFalse(nullUsernameMatches);
    }

    @Test
    void validationRejectsNullOrBlankFields() {
        Trainee withoutFirstName = new Trainee(null, EMPTY_NAME, LAST_NAME, null, null, true, null, null);
        Trainee withoutLastName = new Trainee(null, FIRST_NAME, EMPTY_NAME, null, null, true, null, null);

        assertThrows(ValidationException.class, () -> traineeService.create(null));
        assertThrows(ValidationException.class, () -> traineeService.create(withoutFirstName));
        assertThrows(ValidationException.class, () -> traineeService.create(withoutLastName));
    }

    private void mockDefaultCreation() {
        when(traineeDao.create(any(Trainee.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    private Trainee trainee(String firstName, String lastName) {
        return traineeWithId(null, firstName, lastName);
    }

    private Trainee traineeWithId(Long id, String firstName, String lastName) {
        return new Trainee(id, firstName, lastName, firstName + "." + lastName, DEFAULT_PASSWORD, true,
                DATE_OF_BIRTH, DEFAULT_ADDRESS);
    }
}
