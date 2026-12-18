package com.author.crm.service;

import com.author.crm.application.security.PasswordHasher;
import com.author.crm.application.service.impl.TrainerServiceImpl;
import com.author.crm.application.service.impl.TrainingTypeServiceImpl;
import com.author.crm.application.service.impl.UsernameGenerator;
import com.author.crm.domain.dao.TrainerDao;
import com.author.crm.domain.dao.TrainingTypeDao;
import com.author.crm.domain.dao.UserDao;
import com.author.crm.domain.exception.ValidationException;
import com.author.crm.domain.model.Trainer;
import com.author.crm.domain.model.TrainingType;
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
    private static final TrainingType YOGA_TYPE = TrainingType.YOGA;
    private static final long MISSING_TRAINER_ID = 999L;
    private static final String NOT_FOUND_MESSAGE = "Trainer not found: " + MISSING_TRAINER_ID;
    private static final TrainingType MISSING_TYPE_NAME = TrainingType.ZUMBA;
    private static final String DEFAULT_PASSWORD = "password";
    private static final String UNASSIGNED_FIRST_NAME = "Coach";
    private static final String UNASSIGNED_LAST_NAME = "Free";
    private static final String TRAINEE_USERNAME = "trainee.user";
    private static final String EMPTY_NAME = "";
    private static final int EXPECTED_TRAINER_COUNT = 1;
    private static final int GENERATED_PASSWORD_LENGTH = 10;
    private static final long PROFILE_ID = 1L;
    private static final long UNASSIGNED_TRAINER_ID = 2L;
    private static final String HASHED_PREFIX = "hashed:";

    @Mock
    private TrainerDao trainerDao;
    @Mock
    private TrainingTypeDao trainingTypeDao;
    @Mock
    private UserDao userDao;
    @Mock
    private PasswordHasher passwordHasher;
    private TrainerServiceImpl trainerService;

    @BeforeEach
    void setUp() {
        trainerService = new TrainerServiceImpl(
                trainerDao,
                new UsernameGenerator(userDao),
                new TrainingTypeServiceImpl(trainingTypeDao),
                passwordHasher
        );
    }

    @Test
    void createsTrainerWithCredentialsAndDelegatesToDao() {
        mockDefaultCreation();
        Trainer trainer = trainer(FIRST_NAME, LAST_NAME);

        Trainer created = trainerService.create(trainer);

        assertSame(trainer, created);
        assertEquals(USERNAME, trainer.getUser().getUsername());
        assertEquals(GENERATED_PASSWORD_LENGTH, trainer.getUser().getPassword().length());
        verify(passwordHasher).encode(trainer.getUser().getPassword());
        verify(trainerDao).create(trainer);
    }

    @Test
    void avoidsCollisionWithExistingTraineeUsername() {
        mockDefaultCreation();
        when(userDao.existsByUsername(COLLIDING_TRAINEE_USERNAME)).thenReturn(true);

        Trainer trainer = trainerService.create(trainer(COLLIDING_FIRST_NAME, COLLIDING_LAST_NAME));

        assertEquals(EXPECTED_COLLISION_USERNAME, trainer.getUser().getUsername());
        verify(userDao).existsByUsername(COLLIDING_TRAINEE_USERNAME);
        verify(userDao).existsByUsername(EXPECTED_COLLISION_USERNAME);
    }

    @Test
    void delegatesUpdateSelectAndSelectAll() {
        Trainer trainer = trainerWithId(PROFILE_ID, EXISTING_FIRST_NAME, EXISTING_LAST_NAME);
        when(trainingTypeDao.existsByType(YOGA_TYPE)).thenReturn(true);
        when(trainerDao.findByUsername(trainer.getUser().getUsername())).thenReturn(Optional.of(trainer));
        when(trainerDao.findById(PROFILE_ID)).thenReturn(Optional.of(trainer));
        when(trainerDao.findAll()).thenReturn(List.of(trainer));

        Trainer updated = trainerService.update(trainer);
        Trainer selected = trainerService.select(PROFILE_ID);
        List<Trainer> results = trainerService.selectAll();

        assertSame(trainer, updated);
        assertSame(trainer, selected);
        assertEquals(List.of(trainer), results);
        verify(trainerDao).update(trainer);
        verify(trainerDao).findByUsername(trainer.getUser().getUsername());
        verify(trainerDao).findById(PROFILE_ID);
        verify(trainerDao, atLeastOnce()).findAll();
    }

    @Test
    void updateByUsernameChangesNameAndStatusButPreservesSpecialization() {
        Trainer existing = trainerWithId(PROFILE_ID, FIRST_NAME, LAST_NAME);
        Trainer update = new Trainer(null, FIRST_NAME, LAST_NAME, USERNAME, null, false, null);
        TrainingType specialization = existing.getSpecialization();
        when(trainerDao.findByUsername(USERNAME)).thenReturn(Optional.of(existing));

        Trainer result = trainerService.updateByUsername(USERNAME, update);

        assertSame(existing, result);
        assertFalse(existing.getUser().isActive());
        assertSame(specialization, existing.getSpecialization());
        verify(trainerDao).update(existing);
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
        when(trainingTypeDao.existsByType(MISSING_TYPE_NAME)).thenReturn(false);

        Trainer unknownByType = new Trainer(null, FIRST_NAME, LAST_NAME, null, null, true, MISSING_TYPE_NAME);

        assertThrows(IllegalArgumentException.class,
                () -> trainerService.create(unknownByType));
    }

    @Test
    void returnsEmptyListWhenDaoHasNoTrainers() {
        when(trainerDao.findAll()).thenReturn(List.of());

        List<Trainer> results = trainerService.selectAll();

        assertTrue(results.isEmpty());
        verify(trainerDao).findAll();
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
        Trainer withoutFirstName = new Trainer(null, EMPTY_NAME, LAST_NAME, null, null, true, YOGA_TYPE);
        Trainer withoutLastName = new Trainer(null, FIRST_NAME, EMPTY_NAME, null, null, true, YOGA_TYPE);
        Trainer withoutSpecialization = new Trainer(null, FIRST_NAME, LAST_NAME, null, null, true, null);

        assertThrows(ValidationException.class,
                () -> trainerService.create(null));
        assertThrows(ValidationException.class,
                () -> trainerService.create(withoutFirstName));
        assertThrows(ValidationException.class,
                () -> trainerService.create(withoutLastName));
        assertThrows(ValidationException.class,
                () -> trainerService.create(withoutSpecialization));
    }

    private void mockDefaultCreation() {
        when(trainingTypeDao.existsByType(YOGA_TYPE)).thenReturn(true);
        when(passwordHasher.encode(any(String.class)))
                .thenAnswer(invocation -> HASHED_PREFIX + invocation.getArgument(0));
        when(trainerDao.create(any(Trainer.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    private Trainer trainer(String firstName, String lastName) {
        return trainerWithId(null, firstName, lastName);
    }

    private Trainer trainerWithId(Long id, String firstName, String lastName) {
        return new Trainer(id, firstName, lastName, firstName + "." + lastName, DEFAULT_PASSWORD, true, YOGA_TYPE);
    }
}
