package com.author.crm.service;

import com.author.crm.domain.dao.TraineeDao;
import com.author.crm.domain.dao.TrainerDao;
import com.author.crm.domain.dao.TrainingDao;
import com.author.crm.domain.dao.TrainingTypeDao;
import com.author.crm.domain.dao.UserDao;
import com.author.crm.domain.exception.AccessDeniedException;
import com.author.crm.domain.exception.ValidationException;
import com.author.crm.domain.model.Trainee;
import com.author.crm.domain.model.TraineeTrainingCriteria;
import com.author.crm.domain.model.Trainer;
import com.author.crm.domain.model.TrainerTrainingCriteria;
import com.author.crm.domain.model.Training;
import com.author.crm.domain.model.TrainingType;
import com.author.crm.domain.model.User;
import com.author.crm.application.security.PasswordHasher;
import com.author.crm.application.service.impl.TraineeServiceImpl;
import com.author.crm.application.service.impl.TrainerServiceImpl;
import com.author.crm.application.service.impl.TrainingServiceImpl;
import com.author.crm.application.service.impl.TrainingTypeServiceImpl;
import com.author.crm.application.service.impl.UsernameGenerator;
import com.author.crm.application.workload.TrainerWorkloadNotifier;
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
    private static final TrainingType FITNESS_TYPE = TrainingType.FITNESS;
    private static final long MISSING_TRAINING_ID = 999L;
    private static final String NOT_FOUND_MESSAGE = "Training not found: " + MISSING_TRAINING_ID;
    private static final TrainingType YOGA_TYPE = TrainingType.YOGA;
    private static final String YOGA_TRAINING_NAME = "Yoga Flow";
    private static final String DEFAULT_YOGA_TRAINING_NAME = "Default Yoga";
    private static final TrainingType MISSING_TYPE_NAME = TrainingType.ZUMBA;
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
    private static final int EXPECTED_TRAINING_COUNT = 1;
    private static final long TRAINEE_ID = 1L;
    private static final long TRAINER_ID = 2L;
    private static final long PERSISTED_TRAINING_ID = 7L;
    private static final int TRAINING_DURATION = 45;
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
    @Mock
    private PasswordHasher passwordHasher;
    @Mock
    private TrainerWorkloadNotifier workloadNotifier;
    private TrainingServiceImpl service;

    @BeforeEach
    void setUp() {
        TrainingTypeServiceImpl trainingTypeService = new TrainingTypeServiceImpl(trainingTypeDao);
        UsernameGenerator usernameGenerator = new UsernameGenerator(userDao);
        TraineeServiceImpl traineeService = new TraineeServiceImpl(
                traineeDao, trainerDao, trainingDao, usernameGenerator, passwordHasher, workloadNotifier);
        TrainerServiceImpl trainerService = new TrainerServiceImpl(trainerDao, usernameGenerator, trainingTypeService, passwordHasher);
        service = new TrainingServiceImpl(trainingDao, traineeService, trainerService, trainingTypeService, workloadNotifier);
    }

    @Test
    void delegatesCreateSelectAndSelectAll() {
        Training training = training(TRAINING_ID);
        Trainee trainee = trainee();
        Trainer trainer = trainer();

        when(traineeDao.findByUsername(TRAINEE_USERNAME)).thenReturn(Optional.of(trainee));
        when(trainerDao.findByUsername(TRAINER_USERNAME)).thenReturn(Optional.of(trainer));
        when(trainingTypeDao.existsByType(FITNESS_TYPE)).thenReturn(true);
        when(trainingDao.create(training)).thenReturn(training);
        when(trainingDao.findById(TRAINING_ID)).thenReturn(Optional.of(training));
        when(trainingDao.findAll()).thenReturn(List.of(training));

        Training created = service.createForTrainer(TRAINER_USERNAME, training);
        Training selected = service.select(TRAINING_ID);
        List<Training> allTrainings = service.selectAll();

        assertSame(training, created);
        assertSame(FITNESS_TYPE, training.getType());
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
        Trainee trainee = trainee();
        Trainer trainer = trainer();

        when(traineeDao.findByUsername(TRAINEE_USERNAME)).thenReturn(Optional.of(trainee));
        when(trainerDao.findByUsername(TRAINER_USERNAME)).thenReturn(Optional.of(trainer));
        when(trainingTypeDao.existsByType(FITNESS_TYPE)).thenReturn(true);
        when(trainingDao.create(requested)).thenReturn(persisted);

        Training created = service.createForTrainer(TRAINER_USERNAME, requested);

        assertSame(persisted, created);
        verify(trainingDao).create(requested);
        verify(workloadNotifier).notifyTrainingAdded(persisted);
    }

    @Test
    void resolvesTrainingTypeAndFallsBackToTrainerSpecializationWhenNull() {
        Trainee trainee = trainee();
        Trainer trainer = trainer();
        trainer.setSpecialization(YOGA_TYPE);

        when(traineeDao.findByUsername(TRAINEE_USERNAME)).thenReturn(Optional.of(trainee));
        when(trainerDao.findByUsername(TRAINER_USERNAME)).thenReturn(Optional.of(trainer));
        when(trainingTypeDao.existsByType(YOGA_TYPE)).thenReturn(true);
        when(trainingDao.create(any(Training.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Training withExplicitType = new Training(null, trainee(), trainer(), YOGA_TRAINING_NAME, YOGA_TYPE,
                TRAINING_DATE, TRAINING_DURATION);
        Training withNullType = new Training(null, trainee(), trainer(), DEFAULT_YOGA_TRAINING_NAME, null,
                NEXT_TRAINING_DATE, TRAINING_DURATION);

        Training foundExplicit = service.createForTrainer(TRAINER_USERNAME, withExplicitType);
        Training foundBySpecialization = service.createForTrainer(TRAINER_USERNAME, withNullType);

        assertSame(YOGA_TYPE, foundExplicit.getType());
        assertSame(YOGA_TYPE, foundBySpecialization.getType());
    }

    @Test
    void throwsExceptionWhenTrainingTypeDoesNotExist() {
        Trainee trainee = trainee();
        Trainer trainer = trainer();

        when(traineeDao.findByUsername(TRAINEE_USERNAME)).thenReturn(Optional.of(trainee));
        when(trainerDao.findByUsername(TRAINER_USERNAME)).thenReturn(Optional.of(trainer));
        when(trainingTypeDao.existsByType(MISSING_TYPE_NAME)).thenReturn(false);

        Training unknownType = new Training(null, trainee(), trainer(), SESSION_NAME, MISSING_TYPE_NAME,
                TRAINING_DATE, TRAINING_DURATION);

        assertThrows(IllegalArgumentException.class, () -> service.createForTrainer(TRAINER_USERNAME, unknownType));
    }

    @Test
    void delegatesCriteriaQueriesToDao() {
        TraineeTrainingCriteria traineeCriteria = new TraineeTrainingCriteria(
                FILTER_DATE, FILTER_DATE, TRAINER_NAME_FILTER, YOGA_TYPE);
        TrainerTrainingCriteria trainerCriteria = new TrainerTrainingCriteria(
                FILTER_DATE, FILTER_DATE, TRAINEE_NAME_FILTER);
        when(trainingDao.findTraineeTrainings(TRAINEE_USERNAME, traineeCriteria))
                .thenReturn(List.of(training(TRAINING_ID)));
        when(trainingDao.findTrainerTrainings(TRAINER_USERNAME, trainerCriteria))
                .thenReturn(List.of(training(TRAINING_ID)));

        List<Training> traineeTrainings = service.getTraineeTrainings(TRAINEE_USERNAME, traineeCriteria);
        List<Training> trainerTrainings = service.getTrainerTrainings(TRAINER_USERNAME, trainerCriteria);

        assertEquals(EXPECTED_TRAINING_COUNT, traineeTrainings.size());
        assertEquals(EXPECTED_TRAINING_COUNT, trainerTrainings.size());
        verify(trainingDao).findTraineeTrainings(TRAINEE_USERNAME, traineeCriteria);
        verify(trainingDao).findTrainerTrainings(TRAINER_USERNAME, trainerCriteria);
    }

    @Test
    void rejectsReversedTrainingPeriodsBeforeQueryingDao() {
        assertThrows(ValidationException.class, () -> service.getTraineeTrainings(
                TRAINEE_USERNAME, new TraineeTrainingCriteria(FILTER_DATE, TRAINING_DATE, TRAINER_NAME_FILTER, YOGA_TYPE)));
        assertThrows(ValidationException.class, () -> service.getTrainerTrainings(
                TRAINER_USERNAME, new TrainerTrainingCriteria(FILTER_DATE, TRAINING_DATE, TRAINEE_NAME_FILTER)));

        verifyNoInteractions(trainingDao);
    }

    @Test
    void validationRejectsInvalidTraining() {
        Training withoutName = new Training(null, trainee(), trainer(), EMPTY_TRAINING_NAME, YOGA_TYPE,
                FILTER_DATE, DEFAULT_DURATION);
        Training withoutDate = new Training(null, trainee(), trainer(), TRAINING_NAME, YOGA_TYPE,
                null, DEFAULT_DURATION);
        Training withNegativeDuration = new Training(null, trainee(), trainer(), TRAINING_NAME, YOGA_TYPE,
                FILTER_DATE, NEGATIVE_DURATION);

        assertThrows(ValidationException.class, () -> service.createForTrainer(TRAINER_USERNAME, null));
        assertThrows(ValidationException.class, () -> service.createForTrainer(TRAINER_USERNAME, withoutName));
        assertThrows(ValidationException.class, () -> service.createForTrainer(TRAINER_USERNAME, withoutDate));
        assertThrows(ValidationException.class, () -> service.createForTrainer(TRAINER_USERNAME, withNegativeDuration));
    }

    @Test
    void throwsExceptionWhenTraineeOrTrainerDoesNotExist() {
        Training training = training(null);
        when(trainerDao.findByUsername(TRAINER_USERNAME))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(trainer()));

        assertThrows(IllegalArgumentException.class, () -> service.createForTrainer(TRAINER_USERNAME, training));

        when(traineeDao.findByUsername(TRAINEE_USERNAME)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> service.createForTrainer(TRAINER_USERNAME, training));
    }

    @Test
    void rejectsDifferentTrainerWithAccessDenied() {
        Training training = training(null);
        when(trainerDao.findByUsername(TRAINER_USERNAME)).thenReturn(Optional.of(trainer()));

        assertThrows(AccessDeniedException.class, () -> service.createForTrainer("Other.Trainer", training));
        verifyNoInteractions(traineeDao, trainingDao, workloadNotifier);
    }

    @Test
    void deletesTrainingAndNotifiesWorkloadForOwningTrainer() {
        Training training = training(TRAINING_ID);
        when(trainingDao.findById(TRAINING_ID)).thenReturn(Optional.of(training));
        when(trainingDao.deleteById(TRAINING_ID)).thenReturn(true);

        service.deleteForTrainer(TRAINER_USERNAME, TRAINING_ID);

        verify(trainingDao).deleteById(TRAINING_ID);
        verify(workloadNotifier).notifyTrainingDeleted(training);
    }

    @Test
    void rejectsDeleteByDifferentTrainerWithoutDeletingOrNotifying() {
        Training training = training(TRAINING_ID);
        when(trainingDao.findById(TRAINING_ID)).thenReturn(Optional.of(training));

        assertThrows(AccessDeniedException.class, () -> service.deleteForTrainer("Other.Trainer", TRAINING_ID));
        verify(trainingDao, never()).deleteById(any());
        verifyNoInteractions(workloadNotifier);
    }

    @Test
    void throwsWhenDeletingMissingTraining() {
        when(trainingDao.findById(MISSING_TRAINING_ID)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> service.deleteForTrainer(TRAINER_USERNAME, MISSING_TRAINING_ID));
        verify(trainingDao, never()).deleteById(any());
        verifyNoInteractions(workloadNotifier);
    }

    private Training training(Long id) {
        return new Training(id, trainee(), trainer(), CARDIO_TRAINING_NAME, FITNESS_TYPE,
                TRAINING_DATE, TRAINING_DURATION);
    }

    private Trainee trainee() {
        Trainee trainee = new Trainee(TRAINEE_ID);
        trainee.setUser(new User(null, null, TRAINEE_USERNAME, null, true));
        return trainee;
    }

    private Trainer trainer() {
        Trainer trainer = new Trainer(TRAINER_ID);
        trainer.setUser(new User(null, null, TRAINER_USERNAME, null, true));
        return trainer;
    }
}
