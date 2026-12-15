package com.author.crm.service;

import com.author.crm.dao.TraineeDao;
import com.author.crm.dao.TrainerDao;
import com.author.crm.dao.TrainingDao;
import com.author.crm.dao.TrainingTypeDao;
import com.author.crm.dao.UserDao;
import com.author.crm.exception.ValidationException;
import com.author.crm.model.Trainee;
import com.author.crm.model.Trainer;
import com.author.crm.model.Training;
import com.author.crm.model.TrainingType;
import com.author.crm.model.User;
import com.author.crm.service.impl.TraineeServiceImpl;
import com.author.crm.service.impl.TrainerServiceImpl;
import com.author.crm.service.impl.TrainingServiceImpl;
import com.author.crm.service.impl.TrainingTypeServiceImpl;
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
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TrainingServiceTest {
    private static final String FITNESS_TYPE = "Fitness";
    private static final long MISSING_TRAINING_ID = 999L;
    private static final String NOT_FOUND_MESSAGE = "Training not found: " + MISSING_TRAINING_ID;
    private static final String YOGA_TYPE = "Yoga";
    private static final String YOGA_TRAINING_NAME = "Yoga Flow";
    private static final String DEFAULT_YOGA_TRAINING_NAME = "Default Yoga";
    private static final String UNKNOWN_TYPE_NAME = "Unknown";
    private static final String SESSION_NAME = "Session";
    private static final String TRAINEE_USERNAME = "trainee.user";
    private static final String TRAINER_NAME_FILTER = "Trainer";
    private static final String TRAINER_USERNAME = "trainer.user";
    private static final String TRAINEE_NAME_FILTER = "Trainee";
    private static final String EMPTY_TRAINING_NAME = "";
    private static final String TRAINING_NAME = "Training";
    private static final String CARDIO_TRAINING_NAME = "Cardio Blast";
    private static final LocalDate TRAINING_DATE = LocalDate.of(2026, 5, 1);
    private static final LocalDate NEXT_TRAINING_DATE = LocalDate.of(2026, 5, 2);
    private static final LocalDate FILTER_DATE = LocalDate.of(2026, 5, 3);
    private static final long TRAINING_ID = 1L;
    private static final long FITNESS_TYPE_ID = 1L;
    private static final long YOGA_TYPE_ID = 2L;
    private static final int EXPECTED_TRAINING_COUNT = 1;
    private static final long TRAINEE_ID = 1L;
    private static final long TRAINER_ID = 2L;
    private static final long PERSISTED_TRAINING_ID = 7L;
    private static final int TRAINING_DURATION = 45;
    private static final long MISSING_TYPE_ID = 99L;
    private static final int DEFAULT_DURATION = 60;
    private static final int NEGATIVE_DURATION = -5;

    @Mock
    private TrainingDao trainingDao;
    @Mock
    private TraineeDao traineeDao;
    @Mock
    private TrainerDao trainerDao;
    @Mock
    private TrainingTypeDao trainingTypeDao;
    @Mock
    private UserDao userDao;
    private TrainingServiceImpl service;

    @BeforeEach
    void setUp() {
        TrainingTypeServiceImpl trainingTypeService = new TrainingTypeServiceImpl(trainingTypeDao);
        UsernameGenerator usernameGenerator = new UsernameGenerator(userDao);
        TraineeServiceImpl traineeService = new TraineeServiceImpl(traineeDao, trainerDao, usernameGenerator);
        TrainerServiceImpl trainerService = new TrainerServiceImpl(trainerDao, usernameGenerator, trainingTypeService);
        service = new TrainingServiceImpl(trainingDao, traineeService, trainerService, trainingTypeService);
    }

    @Test
    void delegatesCreateSelectAndSelectAll() {
        Training training = training(TRAINING_ID);
        Trainee trainee = new Trainee();
        Trainer trainer = trainer();
        TrainingType fitnessType = new TrainingType(FITNESS_TYPE_ID, FITNESS_TYPE);

        when(traineeDao.findById(TRAINEE_ID)).thenReturn(Optional.of(trainee));
        when(trainerDao.findById(TRAINER_ID)).thenReturn(Optional.of(trainer));
        when(trainingTypeDao.findByName(FITNESS_TYPE)).thenReturn(Optional.of(fitnessType));
        when(trainingDao.create(training)).thenReturn(training);
        when(trainingDao.findById(TRAINING_ID)).thenReturn(Optional.of(training));
        when(trainingDao.findAll()).thenReturn(List.of(training));

        Training created = service.createForTrainer(TRAINER_USERNAME, training);
        Training selected = service.select(TRAINING_ID);
        List<Training> allTrainings = service.selectAll();

        assertSame(training, created);
        assertSame(fitnessType, training.getType());
        assertSame(training, selected);
        assertEquals(List.of(training), allTrainings);
        verify(trainingDao).create(training);
        verify(trainingDao).findById(TRAINING_ID);
        verify(trainingDao).findAll();
    }

    @Test
    void throwsExceptionWhenSelectingNonExistentTraining() {
        when(trainingDao.findById(MISSING_TRAINING_ID)).thenReturn(Optional.empty());

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class, () -> service.select(MISSING_TRAINING_ID)
        );

        assertEquals(NOT_FOUND_MESSAGE, exception.getMessage());
    }

    @Test
    void returnsEmptyListWhenDaoHasNoTrainings() {
        when(trainingDao.findAll()).thenReturn(List.of());

        List<Training> results = service.selectAll();

        assertTrue(results.isEmpty());
        verify(trainingDao).findAll();
    }

    @Test
    void returnsDaoResultWhenCreatingTraining() {
        Training requested = training(null);
        Training persisted = training(PERSISTED_TRAINING_ID);
        Trainee trainee = new Trainee();
        Trainer trainer = trainer();
        TrainingType fitnessType = new TrainingType(FITNESS_TYPE_ID, FITNESS_TYPE);

        when(traineeDao.findById(TRAINEE_ID)).thenReturn(Optional.of(trainee));
        when(trainerDao.findById(TRAINER_ID)).thenReturn(Optional.of(trainer));
        when(trainingTypeDao.findByName(FITNESS_TYPE)).thenReturn(Optional.of(fitnessType));
        when(trainingDao.create(requested)).thenReturn(persisted);

        Training created = service.createForTrainer(TRAINER_USERNAME, requested);

        assertSame(persisted, created);
        verify(trainingDao).create(requested);
    }

    @Test
    void resolvesTrainingTypeByIdAndFallsBackToTrainerSpecializationWhenNull() {
        Trainee trainee = new Trainee();
        TrainingType yogaType = new TrainingType(YOGA_TYPE_ID, YOGA_TYPE);
        Trainer trainer = trainer();
        trainer.setSpecialization(yogaType);

        when(traineeDao.findById(TRAINEE_ID)).thenReturn(Optional.of(trainee));
        when(trainerDao.findById(TRAINER_ID)).thenReturn(Optional.of(trainer));
        when(trainingTypeDao.findById(YOGA_TYPE_ID)).thenReturn(Optional.of(yogaType));
        when(trainingDao.create(any(Training.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Training withTypeById = new Training(null, TRAINEE_ID, TRAINER_ID, YOGA_TRAINING_NAME, new TrainingType(YOGA_TYPE_ID, null),
                TRAINING_DATE, TRAINING_DURATION);
        Training withNullType = new Training(null, TRAINEE_ID, TRAINER_ID, DEFAULT_YOGA_TRAINING_NAME, null,
                NEXT_TRAINING_DATE, TRAINING_DURATION);

        Training foundById = service.createForTrainer(TRAINER_USERNAME, withTypeById);
        Training foundBySpecialization = service.createForTrainer(TRAINER_USERNAME, withNullType);

        assertSame(yogaType, foundById.getType());
        assertSame(yogaType, foundBySpecialization.getType());
    }

    @Test
    void throwsExceptionWhenTrainingTypeDoesNotExistOrHasNoIdentifier() {
        Trainee trainee = new Trainee();
        Trainer trainer = trainer();

        when(traineeDao.findById(TRAINEE_ID)).thenReturn(Optional.of(trainee));
        when(trainerDao.findById(TRAINER_ID)).thenReturn(Optional.of(trainer));
        when(trainingTypeDao.findById(MISSING_TYPE_ID)).thenReturn(Optional.empty());
        when(trainingTypeDao.findByName(UNKNOWN_TYPE_NAME)).thenReturn(Optional.empty());

        Training unknownById = new Training(null, TRAINEE_ID, TRAINER_ID, SESSION_NAME, new TrainingType(MISSING_TYPE_ID, null),
                TRAINING_DATE, TRAINING_DURATION);
        Training unknownByName = new Training(null, TRAINEE_ID, TRAINER_ID, SESSION_NAME, new TrainingType(UNKNOWN_TYPE_NAME),
                TRAINING_DATE, TRAINING_DURATION);
        Training withoutIdentifier = new Training(null, TRAINEE_ID, TRAINER_ID, SESSION_NAME, new TrainingType(),
                TRAINING_DATE, TRAINING_DURATION);

        assertThrows(IllegalArgumentException.class, () -> service.createForTrainer(TRAINER_USERNAME, unknownById));
        assertThrows(IllegalArgumentException.class, () -> service.createForTrainer(TRAINER_USERNAME, unknownByName));
        assertThrows(IllegalArgumentException.class, () -> service.createForTrainer(TRAINER_USERNAME, withoutIdentifier));
    }

    @Test
    void delegatesCriteriaQueriesToDao() {
        when(trainingDao.findTraineeTrainings(TRAINEE_USERNAME, FILTER_DATE, FILTER_DATE, TRAINER_NAME_FILTER, YOGA_TYPE))
                .thenReturn(List.of(training(TRAINING_ID)));
        when(trainingDao.findTrainerTrainings(TRAINER_USERNAME, FILTER_DATE, FILTER_DATE, TRAINEE_NAME_FILTER))
                .thenReturn(List.of(training(TRAINING_ID)));

        List<Training> traineeTrainings = service.getTraineeTrainings(TRAINEE_USERNAME, FILTER_DATE, FILTER_DATE, TRAINER_NAME_FILTER, YOGA_TYPE);
        List<Training> trainerTrainings = service.getTrainerTrainings(TRAINER_USERNAME, FILTER_DATE, FILTER_DATE, TRAINEE_NAME_FILTER);

        assertEquals(EXPECTED_TRAINING_COUNT, traineeTrainings.size());
        assertEquals(EXPECTED_TRAINING_COUNT, trainerTrainings.size());
        verify(trainingDao).findTraineeTrainings(TRAINEE_USERNAME, FILTER_DATE, FILTER_DATE, TRAINER_NAME_FILTER, YOGA_TYPE);
        verify(trainingDao).findTrainerTrainings(TRAINER_USERNAME, FILTER_DATE, FILTER_DATE, TRAINEE_NAME_FILTER);
    }

    @Test
    void validationRejectsInvalidTraining() {
        Training withoutName = new Training(null, TRAINEE_ID, TRAINER_ID, EMPTY_TRAINING_NAME, new TrainingType(YOGA_TYPE),
                FILTER_DATE, DEFAULT_DURATION);
        Training withoutDate = new Training(null, TRAINEE_ID, TRAINER_ID, TRAINING_NAME, new TrainingType(YOGA_TYPE),
                null, DEFAULT_DURATION);
        Training withNegativeDuration = new Training(null, TRAINEE_ID, TRAINER_ID, TRAINING_NAME, new TrainingType(YOGA_TYPE),
                FILTER_DATE, NEGATIVE_DURATION);

        assertThrows(ValidationException.class, () -> service.createForTrainer(TRAINER_USERNAME, null));
        assertThrows(ValidationException.class, () -> service.createForTrainer(TRAINER_USERNAME, withoutName));
        assertThrows(ValidationException.class, () -> service.createForTrainer(TRAINER_USERNAME, withoutDate));
        assertThrows(ValidationException.class, () -> service.createForTrainer(TRAINER_USERNAME, withNegativeDuration));
    }

    @Test
    void throwsExceptionWhenTraineeOrTrainerDoesNotExist() {
        Training training = training(null);
        when(trainerDao.findById(TRAINER_ID))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(trainer()));

        assertThrows(IllegalArgumentException.class, () -> service.createForTrainer(TRAINER_USERNAME, training));

        when(traineeDao.findById(TRAINEE_ID)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> service.createForTrainer(TRAINER_USERNAME, training));
    }

    private Training training(Long id) {
        return new Training(id, TRAINEE_ID, TRAINER_ID, CARDIO_TRAINING_NAME, new TrainingType(FITNESS_TYPE),
                TRAINING_DATE, TRAINING_DURATION);
    }

    private Trainer trainer() {
        Trainer trainer = new Trainer();
        trainer.setUser(new User(null, null, TRAINER_USERNAME, null, true));
        return trainer;
    }
}
