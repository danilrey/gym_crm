package com.author.crm.service;

import com.author.crm.application.security.PasswordHasher;
import com.author.crm.application.service.impl.TraineeServiceImpl;
import com.author.crm.application.service.impl.UsernameGenerator;
import com.author.crm.application.workload.TrainerWorkloadNotifier;
import com.author.crm.domain.dao.TraineeDao;
import com.author.crm.domain.dao.TrainerDao;
import com.author.crm.domain.dao.TrainingDao;
import com.author.crm.domain.dao.UserDao;
import com.author.crm.domain.exception.ValidationException;
import com.author.crm.domain.model.Trainee;
import com.author.crm.domain.model.Trainer;
import com.author.crm.domain.model.Training;
import com.author.crm.domain.model.TrainingType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
    private static final long MISSING_TRAINEE_ID = 999L;
    private static final String NOT_FOUND_MESSAGE = "Trainee not found: " + MISSING_TRAINEE_ID;
    private static final String DEFAULT_PASSWORD = "password";
    private static final String UNKNOWN_USERNAME = "Unknown";
    private static final String ACTIVE_LAST_NAME = "Trainee";
    private static final String PROFILE_LAST_NAME = "User";
    private static final String TRAINEE_USERNAME = "Trainee.User";
    private static final String ASSIGNED_TRAINER_FIRST_NAME = "Trainer";
    private static final String ASSIGNED_TRAINER_LAST_NAME = "One";
    private static final String ASSIGNED_TRAINER_USERNAME = "Trainer.One";
    private static final String ASSIGNED_TRAINER_PASSWORD = "pass";
    private static final String MISSING_TRAINER_USERNAME = "Missing.Trainer";
    private static final TrainingType YOGA_TYPE = TrainingType.YOGA;
    private static final String EMPTY_NAME = "";
    private static final String DEFAULT_ADDRESS = "Address";
    private static final LocalDate DATE_OF_BIRTH = LocalDate.of(1990, 1, 1);
    private static final int EXPECTED_TRAINER_COUNT = 1;
    private static final int GENERATED_PASSWORD_LENGTH = 10;
    private static final long PROFILE_ID = 1L;
    private static final String HASHED_PREFIX = "hashed:";

    @Mock
    private TraineeDao traineeDao;
    @Mock
    private TrainerDao trainerDao;
    @Mock
    private TrainingDao trainingDao;
    @Mock
    private UserDao userDao;
    @Mock
    private PasswordHasher passwordHasher;
    @Mock
    private TrainerWorkloadNotifier workloadNotifier;
    private TraineeServiceImpl traineeService;

    @BeforeEach
    void setUp() {
        traineeService = new TraineeServiceImpl(
                traineeDao, trainerDao, trainingDao, new UsernameGenerator(userDao), passwordHasher, workloadNotifier);
    }

    @Test
    void createsTraineeWithCredentialsAndDelegatesToDao() {
        mockDefaultCreation();
        Trainee trainee = trainee(FIRST_NAME, LAST_NAME);

        Trainee created = traineeService.create(trainee);

        assertSame(trainee, created);
        assertEquals(USERNAME, trainee.getUser().getUsername());
        assertEquals(GENERATED_PASSWORD_LENGTH, trainee.getUser().getPassword().length());
        verify(passwordHasher).encode(trainee.getUser().getPassword());
        verify(traineeDao).create(trainee);
    }

    @Test
    void addsTrainerToTraineeOnlyWhenNotAlreadyAssigned() {
        Trainee trainee = trainee(FIRST_NAME, LAST_NAME);
        Trainer trainer = new Trainer();

        traineeService.addTrainerIfMissing(trainee, trainer);
        traineeService.addTrainerIfMissing(trainee, trainer);

        assertEquals(Set.of(trainer), trainee.getTrainers());
        verify(traineeDao).update(trainee);
    }

    @Test
    void avoidsCollisionWithExistingTrainerUsername() {
        mockDefaultCreation();
        when(userDao.existsByUsername(COLLIDING_TRAINER_USERNAME)).thenReturn(true);

        Trainee trainee = traineeService.create(trainee(COLLIDING_FIRST_NAME, COLLIDING_LAST_NAME));

        assertEquals(EXPECTED_COLLISION_USERNAME, trainee.getUser().getUsername());
        verify(userDao).existsByUsername(COLLIDING_TRAINER_USERNAME);
        verify(userDao).existsByUsername(EXPECTED_COLLISION_USERNAME);
    }

    @Test
    void delegatesUpdateDeleteSelectAndSelectAll() {
        Trainee trainee = traineeWithId(PROFILE_ID, EXISTING_FIRST_NAME, EXISTING_LAST_NAME);
        when(traineeDao.findByUsername(trainee.getUser().getUsername())).thenReturn(Optional.of(trainee));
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
        verify(traineeDao).findByUsername(trainee.getUser().getUsername());
        verify(traineeDao, atLeastOnce()).findById(PROFILE_ID);
        verify(traineeDao, atLeastOnce()).findAll();
    }

    @Test
    void updateByUsernameUpdatesActiveStatus() {
        Trainee existing = traineeWithId(PROFILE_ID, FIRST_NAME, LAST_NAME);
        Trainee update = new Trainee(null, FIRST_NAME, LAST_NAME, USERNAME, null, false, DATE_OF_BIRTH, DEFAULT_ADDRESS);
        when(traineeDao.findByUsername(USERNAME)).thenReturn(Optional.of(existing));

        Trainee result = traineeService.updateByUsername(USERNAME, update);

        assertSame(existing, result);
        assertFalse(existing.getUser().isActive());
        verify(traineeDao).update(existing);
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
    void deleteByUsernameSuccessfullyNotifiesDeletedTrainings() {
        Trainee trainee = traineeWithId(PROFILE_ID, FIRST_NAME, LAST_NAME);
        Trainer trainer = new Trainer(PROFILE_ID, ASSIGNED_TRAINER_FIRST_NAME, ASSIGNED_TRAINER_LAST_NAME,
                ASSIGNED_TRAINER_USERNAME, ASSIGNED_TRAINER_PASSWORD, true, YOGA_TYPE);
        Training training = new Training(PROFILE_ID, trainee, trainer, "Morning Yoga", YOGA_TYPE, DATE_OF_BIRTH, 60);
        when(trainingDao.findTraineeTrainings(USERNAME, null)).thenReturn(List.of(training));
        when(traineeDao.deleteByUsername(USERNAME)).thenReturn(true);

        traineeService.deleteByUsername(USERNAME);

        verify(traineeDao).deleteByUsername(USERNAME);
        verify(workloadNotifier).notifyTrainingsDeleted(List.of(training));
    }

    @Test
    void deleteByUsernameThrowsWhenNotFound() {
        when(trainingDao.findTraineeTrainings(UNKNOWN_USERNAME, null)).thenReturn(List.of());
        when(traineeDao.deleteByUsername(UNKNOWN_USERNAME)).thenReturn(false);

        assertThrows(IllegalArgumentException.class, () -> traineeService.deleteByUsername(UNKNOWN_USERNAME));
        verify(workloadNotifier, never()).notifyTrainingsDeleted(any());
    }

    @Test
    void updateTraineeTrainersListUpdatesRelations() {
        Trainee trainee = traineeWithId(PROFILE_ID, ACTIVE_LAST_NAME, PROFILE_LAST_NAME);
        when(traineeDao.findByUsername(TRAINEE_USERNAME)).thenReturn(Optional.of(trainee));

        Trainer trainer1 = new Trainer(PROFILE_ID, ASSIGNED_TRAINER_FIRST_NAME, ASSIGNED_TRAINER_LAST_NAME, ASSIGNED_TRAINER_USERNAME, ASSIGNED_TRAINER_PASSWORD, true, YOGA_TYPE);
        when(trainerDao.findByUsernames(Set.of(ASSIGNED_TRAINER_USERNAME))).thenReturn(List.of(trainer1));

        List<Trainer> updated = traineeService.updateTraineeTrainersList(TRAINEE_USERNAME, List.of(ASSIGNED_TRAINER_USERNAME));

        assertEquals(EXPECTED_TRAINER_COUNT, updated.size());
        assertEquals(ASSIGNED_TRAINER_USERNAME, updated.get(0).getUser().getUsername());
        verify(traineeDao).update(trainee);
    }

    @Test
    void updateTraineeTrainersListThrowsWhenTrainerUsernameIsUnknown() {
        Trainee trainee = traineeWithId(PROFILE_ID, ACTIVE_LAST_NAME, PROFILE_LAST_NAME);
        when(traineeDao.findByUsername(TRAINEE_USERNAME)).thenReturn(Optional.of(trainee));
        when(trainerDao.findByUsernames(Set.of(MISSING_TRAINER_USERNAME))).thenReturn(List.of());

        assertThrows(IllegalArgumentException.class,
                () -> traineeService.updateTraineeTrainersList(TRAINEE_USERNAME, List.of(MISSING_TRAINER_USERNAME)));
        verify(traineeDao, never()).update(any());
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
        when(passwordHasher.encode(any(String.class)))
                .thenAnswer(invocation -> HASHED_PREFIX + invocation.getArgument(0));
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
