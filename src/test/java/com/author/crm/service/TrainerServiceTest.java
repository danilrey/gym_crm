package com.author.crm.service;

import com.author.crm.dao.TrainerDao;
import com.author.crm.dao.TrainingTypeDao;
import com.author.crm.dao.UserDao;
import com.author.crm.exception.AuthenticationException;
import com.author.crm.exception.ValidationException;
import com.author.crm.model.Trainer;
import com.author.crm.model.TrainingType;
import com.author.crm.service.impl.TrainerServiceImpl;
import com.author.crm.service.impl.TrainingTypeServiceImpl;
import com.author.crm.service.impl.UsernameGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainerServiceTest {
    private static final String FIRST_NAME = "John";
    private static final String LAST_NAME = "Doe";
    private static final String USERNAME = "John.Doe";
    private static final String COLLIDING_FIRST_NAME = "Sara";
    private static final String COLLIDING_LAST_NAME = "Connor";
    private static final String COLLIDING_TRAINEE_USERNAME = "Sara.Connor";
    private static final String EXPECTED_COLLISION_USERNAME = "Sara.Connor1";
    private static final String EXISTING_FIRST_NAME = "Mike";
    private static final String EXISTING_LAST_NAME = "Tyson";
    private static final String YOGA_TYPE = "Yoga";
    private static final String NOT_FOUND_MESSAGE = "Trainer not found: 999";
    private static final String UNKNOWN_TYPE_NAME = "Unknown";
    private static final String DEFAULT_PASSWORD = "password";
    private static final String PASSWORD_CHANGE_FIRST_NAME = "Alex";
    private static final String PASSWORD_CHANGE_LAST_NAME = "Smith";
    private static final String OLD_PASSWORD = "oldPass123";
    private static final String PASSWORD_CHANGE_USERNAME = "Alex.Smith";
    private static final String NEW_PASSWORD = "newPass456";
    private static final String WRONG_PASSWORD = "wrongPass";
    private static final String ACTIVE_FIRST_NAME = "Active";
    private static final String ACTIVE_LAST_NAME = "Trainer";
    private static final String ACTIVE_USERNAME = "Active.Trainer";
    private static final String LOGIN_FIRST_NAME = "Test";
    private static final String LOGIN_LAST_NAME = "User";
    private static final String LOGIN_PASSWORD = "secretPass";
    private static final String LOGIN_USERNAME = "Test.User";
    private static final String UNASSIGNED_FIRST_NAME = "Coach";
    private static final String UNASSIGNED_LAST_NAME = "Free";
    private static final String TRAINEE_USERNAME = "trainee.user";
    private static final String EMPTY_NAME = "";
    private static final int EXPECTED_TRAINER_COUNT = 1;
    private static final int GENERATED_PASSWORD_LENGTH = 10;
    private static final long PROFILE_ID = 1L;
    private static final long MISSING_TRAINER_ID = 999L;
    private static final long MISSING_TYPE_ID = 99L;
    private static final long UNASSIGNED_TRAINER_ID = 2L;

    @Mock
    private TrainerDao trainerDao;
    @Mock
    private TrainingTypeDao trainingTypeDao;
    @Mock
    private UserDao userDao;
    private TrainerServiceImpl trainerService;

    @BeforeEach
    void setUp() {
        trainerService = new TrainerServiceImpl(
                trainerDao,
                new UsernameGenerator(userDao),
                new TrainingTypeServiceImpl(trainingTypeDao)
        );
    }

    @Test
    void createsTrainerWithCredentialsAndDelegatesToDao() {
        mockDefaultCreation();
        Trainer trainer = trainer(FIRST_NAME, LAST_NAME);

        Trainer created = trainerService.create(trainer);

        assertSame(trainer, created);
        assertEquals(USERNAME, trainer.getUsername());
        assertEquals(GENERATED_PASSWORD_LENGTH, trainer.getPassword().length());
        verify(trainerDao).create(trainer);
    }

    @Test
    void avoidsCollisionWithExistingTraineeUsername() {
        mockDefaultCreation();
        when(userDao.existsByUsername(COLLIDING_TRAINEE_USERNAME)).thenReturn(true);

        Trainer trainer = trainerService.create(trainer(COLLIDING_FIRST_NAME, COLLIDING_LAST_NAME));

        assertEquals(EXPECTED_COLLISION_USERNAME, trainer.getUsername());
        verify(userDao).existsByUsername(COLLIDING_TRAINEE_USERNAME);
        verify(userDao).existsByUsername(EXPECTED_COLLISION_USERNAME);
    }

    @Test
    void delegatesUpdateSelectAndSelectAll() {
        Trainer trainer = trainerWithId(PROFILE_ID, EXISTING_FIRST_NAME, EXISTING_LAST_NAME);
        when(trainingTypeDao.findByName(YOGA_TYPE)).thenReturn(Optional.of(new TrainingType(PROFILE_ID, YOGA_TYPE)));
        when(trainerDao.update(any(Trainer.class))).thenReturn(true);
        when(trainerDao.findById(PROFILE_ID)).thenReturn(Optional.of(trainer));
        when(trainerDao.findAll()).thenReturn(List.of(trainer));

        Trainer updated = trainerService.update(trainer);
        Trainer selected = trainerService.select(PROFILE_ID);
        List<Trainer> results = trainerService.selectAll();

        assertSame(trainer, updated);
        assertSame(trainer, selected);
        assertEquals(List.of(trainer), results);
        verify(trainerDao).update(trainer);
        verify(trainerDao, times(2)).findById(PROFILE_ID);
        verify(trainerDao, atLeastOnce()).findAll();
    }

    @Test
    void throwsExceptionWhenSelectingNonExistentTrainer() {
        when(trainerDao.findById(MISSING_TRAINER_ID)).thenReturn(Optional.empty());

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class, () -> trainerService.select(MISSING_TRAINER_ID)
        );

        assertEquals(NOT_FOUND_MESSAGE, exception.getMessage());
    }

    @Test
    void throwsExceptionWhenSpecializationDoesNotExistInDatabase() {
        when(trainingTypeDao.findByName(UNKNOWN_TYPE_NAME)).thenReturn(Optional.empty());
        when(trainingTypeDao.findById(MISSING_TYPE_ID)).thenReturn(Optional.empty());

        Trainer unknownByName = new Trainer(null, FIRST_NAME, LAST_NAME, null, null, true, new TrainingType(UNKNOWN_TYPE_NAME));
        Trainer unknownById = new Trainer(null, FIRST_NAME, LAST_NAME, null, null, true, new TrainingType(MISSING_TYPE_ID, null));

        assertThrows(IllegalArgumentException.class, () -> trainerService.create(unknownByName));
        assertThrows(IllegalArgumentException.class, () -> trainerService.create(unknownById));
    }

    @Test
    void returnsEmptyListWhenDaoHasNoTrainers() {
        when(trainerDao.findAll()).thenReturn(List.of());

        List<Trainer> results = trainerService.selectAll();

        assertTrue(results.isEmpty());
        verify(trainerDao).findAll();
    }

    @Test
    void changePasswordSuccessfullyWhenOldPasswordMatches() {
        Trainer trainer = trainerWithId(PROFILE_ID, PASSWORD_CHANGE_FIRST_NAME, PASSWORD_CHANGE_LAST_NAME);
        trainer.setPassword(OLD_PASSWORD);
        when(trainerDao.findByUsername(PASSWORD_CHANGE_USERNAME)).thenReturn(Optional.of(trainer));

        boolean result = trainerService.changePassword(PASSWORD_CHANGE_USERNAME, OLD_PASSWORD, NEW_PASSWORD);

        assertTrue(result);
        assertEquals(NEW_PASSWORD, trainer.getPassword());
        verify(trainerDao).update(trainer);
    }

    @Test
    void changePasswordFailsWhenOldPasswordMismatch() {
        Trainer trainer = trainerWithId(PROFILE_ID, PASSWORD_CHANGE_FIRST_NAME, PASSWORD_CHANGE_LAST_NAME);
        trainer.setPassword(OLD_PASSWORD);
        when(trainerDao.findByUsername(PASSWORD_CHANGE_USERNAME)).thenReturn(Optional.of(trainer));

        assertThrows(AuthenticationException.class, () ->
                trainerService.changePassword(PASSWORD_CHANGE_USERNAME, WRONG_PASSWORD, NEW_PASSWORD));
    }

    @Test
    void activateDeactivateTogglesActiveStatus() {
        Trainer trainer = trainerWithId(PROFILE_ID, ACTIVE_FIRST_NAME, ACTIVE_LAST_NAME);
        trainer.setActive(true);
        when(trainerDao.findByUsername(ACTIVE_USERNAME)).thenReturn(Optional.of(trainer));

        boolean deactivated = trainerService.activateDeactivate(ACTIVE_USERNAME, false);

        assertTrue(deactivated);
        assertFalse(trainer.isActive());

        assertThrows(IllegalStateException.class, () ->
                trainerService.activateDeactivate(ACTIVE_USERNAME, false));
    }

    @Test
    void matchCredentialsVerifiesPassword() {
        Trainer trainer = trainerWithId(PROFILE_ID, LOGIN_FIRST_NAME, LOGIN_LAST_NAME);
        trainer.setPassword(LOGIN_PASSWORD);
        when(trainerDao.findByUsername(LOGIN_USERNAME)).thenReturn(Optional.of(trainer));

        boolean matches = trainerService.matchCredentials(LOGIN_USERNAME, LOGIN_PASSWORD);
        boolean wrongPasswordMatches = trainerService.matchCredentials(LOGIN_USERNAME, WRONG_PASSWORD);
        boolean nullUsernameMatches = trainerService.matchCredentials(null, LOGIN_PASSWORD);

        assertTrue(matches);
        assertFalse(wrongPasswordMatches);
        assertFalse(nullUsernameMatches);
    }

    @Test
    void getUnassignedTrainersForTraineeDelegatesToDao() {
        Trainer unassigned = trainerWithId(UNASSIGNED_TRAINER_ID, UNASSIGNED_FIRST_NAME, UNASSIGNED_LAST_NAME);
        when(trainerDao.findUnassignedTrainersByTraineeUsername(TRAINEE_USERNAME))
                .thenReturn(List.of(unassigned));

        List<Trainer> result = trainerService.getUnassignedTrainersForTrainee(TRAINEE_USERNAME);

        assertEquals(EXPECTED_TRAINER_COUNT, result.size());
        assertSame(unassigned, result.get(0));
    }

    @Test
    void validationRejectsNullOrBlankFields() {
        Trainer withoutFirstName = new Trainer(null, EMPTY_NAME, LAST_NAME, null, null, true, new TrainingType(YOGA_TYPE));
        Trainer withoutLastName = new Trainer(null, FIRST_NAME, EMPTY_NAME, null, null, true, new TrainingType(YOGA_TYPE));
        Trainer withoutSpecialization = new Trainer(null, FIRST_NAME, LAST_NAME, null, null, true, null);

        assertThrows(ValidationException.class, () -> trainerService.create(null));
        assertThrows(ValidationException.class, () -> trainerService.create(withoutFirstName));
        assertThrows(ValidationException.class, () -> trainerService.create(withoutLastName));
        assertThrows(ValidationException.class, () -> trainerService.create(withoutSpecialization));
    }

    private void mockDefaultCreation() {
        when(trainingTypeDao.findByName(YOGA_TYPE)).thenReturn(Optional.of(new TrainingType(PROFILE_ID, YOGA_TYPE)));
        when(trainerDao.create(any(Trainer.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    private Trainer trainer(String firstName, String lastName) {
        return trainerWithId(null, firstName, lastName);
    }

    private Trainer trainerWithId(Long id, String firstName, String lastName) {
        return new Trainer(id, firstName, lastName, firstName + "." + lastName, DEFAULT_PASSWORD, true, new TrainingType(YOGA_TYPE));
    }
}
