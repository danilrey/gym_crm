package com.author.crm.facade;

import com.author.crm.domain.exception.AccessDeniedException;
import com.author.crm.domain.exception.AuthenticationException;
import com.author.crm.domain.model.Credentials;
import com.author.crm.domain.model.Trainee;
import com.author.crm.domain.model.TraineeTrainingCriteria;
import com.author.crm.domain.model.Trainer;
import com.author.crm.domain.model.TrainerTrainingCriteria;
import com.author.crm.domain.model.Training;
import com.author.crm.domain.model.TrainingType;
import com.author.crm.application.facade.Facade;
import com.author.crm.application.service.AuthenticationService;
import com.author.crm.application.service.TraineeService;
import com.author.crm.application.service.TrainerService;
import com.author.crm.application.service.TrainingService;
import com.author.crm.application.service.TrainingTypeService;
import com.author.crm.application.service.UserAccountService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FacadeTest {
    private static final String NEW_PASSWORD = "newPassword";
    private static final String TRAINER_NAME = "Coach";
    private static final TrainingType TRAINING_TYPE = TrainingType.YOGA;
    private static final String TRAINEE_NAME = "Student";
    private static final String ASSIGNED_TRAINER_USERNAME = "Coach.User";
    private static final String INVALID_CREDENTIALS_MESSAGE = "Invalid credentials";
    private static final String USERNAME = "Test.User";
    private static final String PASSWORD = "password";
    private static final Credentials CREDENTIALS = new Credentials(USERNAME, PASSWORD);
    private static final LocalDate FROM = LocalDate.of(2026, 1, 1);
    private static final LocalDate TO = LocalDate.of(2026, 1, 31);

    @Mock
    private TraineeService traineeService;
    @Mock
    private TrainerService trainerService;
    @Mock
    private TrainingService trainingService;
    @Mock
    private TrainingTypeService trainingTypeService;
    @Mock
    private AuthenticationService authenticationService;
    @Mock
    private UserAccountService userAccountService;

    @InjectMocks
    private Facade facade;

    @Test
    void createTrainerDelegatesToService() {
        Trainer trainer = new Trainer();
        when(trainerService.create(trainer)).thenReturn(trainer);

        Trainer result = facade.createTrainer(trainer);

        assertSame(trainer, result);
        verifyNoInteractions(authenticationService);
    }

    @Test
    void createTrainerBySpecializationIdResolvesTypeAndDelegatesToService() {
        Trainer trainer = new Trainer();
        when(trainingTypeService.getById(1L)).thenReturn(TrainingType.YOGA);
        when(trainerService.create(trainer)).thenReturn(trainer);

        Trainer result = facade.createTrainer(trainer, 1L);

        assertSame(trainer, result);
        assertEquals(TrainingType.YOGA, trainer.getSpecialization());
        verifyNoInteractions(authenticationService);
    }

    @Test
    void createTraineeDelegatesToService() {
        Trainee trainee = new Trainee();
        when(traineeService.create(trainee)).thenReturn(trainee);

        Trainee result = facade.createTrainee(trainee);

        assertSame(trainee, result);
        verifyNoInteractions(authenticationService);
    }

    @Test
    void getTrainingTypesDelegatesToService() {
        Map<TrainingType, Long> types = Map.of(TrainingType.YOGA, 1L);
        when(trainingTypeService.selectAllWithIds()).thenReturn(types);

        Map<TrainingType, Long> result = facade.getTrainingTypes(CREDENTIALS);

        assertSame(types, result);
        verify(authenticationService).validateCredentials(CREDENTIALS);
    }

    @Test
    void matchTraineeCredentialsDelegatesToService() {
        when(authenticationService.authenticateTrainee(CREDENTIALS)).thenReturn(true);

        boolean result = facade.matchTraineeCredentials(CREDENTIALS);

        assertTrue(result);
    }

    @Test
    void matchTrainerCredentialsDelegatesToService() {
        when(authenticationService.authenticateTrainer(CREDENTIALS)).thenReturn(true);

        boolean result = facade.matchTrainerCredentials(CREDENTIALS);

        assertTrue(result);
    }

    @Test
    void changePasswordDelegatesToUserAccountService() {
        facade.changePassword(CREDENTIALS, NEW_PASSWORD);

        verify(userAccountService).changePassword(CREDENTIALS, NEW_PASSWORD);
        verifyNoInteractions(traineeService, trainerService);
    }

    @Test
    void changePasswordPropagatesAuthenticationFailure() {
        doThrow(new AuthenticationException(INVALID_CREDENTIALS_MESSAGE))
                .when(userAccountService).changePassword(CREDENTIALS, NEW_PASSWORD);

        assertThrows(AuthenticationException.class, () -> facade.changePassword(CREDENTIALS, NEW_PASSWORD));

        verifyNoInteractions(traineeService, trainerService);
    }

    @Test
    void loginValidatesCredentials() {
        facade.login(USERNAME, PASSWORD);

        verify(authenticationService).validateCredentials(CREDENTIALS);
    }

    @Test
    void selectTrainerProfileDelegatesToService() {
        Trainer trainer = new Trainer();
        when(trainerService.selectByUsername(USERNAME)).thenReturn(trainer);

        Trainer result = facade.selectTrainerProfile(CREDENTIALS);

        assertSame(trainer, result);
        InOrder order = inOrder(authenticationService, trainerService);
        order.verify(authenticationService).validateTrainerCredentials(CREDENTIALS);
        order.verify(trainerService).selectByUsername(USERNAME);
    }

    @Test
    void selectTraineeProfileDelegatesToService() {
        Trainee trainee = new Trainee();
        when(traineeService.selectByUsername(USERNAME)).thenReturn(trainee);

        Trainee result = facade.selectTraineeProfile(CREDENTIALS);

        assertSame(trainee, result);
        InOrder order = inOrder(authenticationService, traineeService);
        order.verify(authenticationService).validateTraineeCredentials(CREDENTIALS);
        order.verify(traineeService).selectByUsername(USERNAME);
    }

    @Test
    void updateTrainerDelegatesToService() {
        Trainer trainer = new Trainer();
        when(trainerService.updateByUsername(USERNAME, trainer)).thenReturn(trainer);

        Trainer result = facade.updateTrainer(CREDENTIALS, trainer);

        assertSame(trainer, result);
        InOrder order = inOrder(authenticationService, trainerService);
        order.verify(authenticationService).validateTrainerCredentials(CREDENTIALS);
        order.verify(trainerService).updateByUsername(USERNAME, trainer);
    }

    @Test
    void updateTraineeDelegatesToService() {
        Trainee trainee = new Trainee();
        when(traineeService.updateByUsername(USERNAME, trainee)).thenReturn(trainee);

        Trainee result = facade.updateTrainee(CREDENTIALS, trainee);

        assertSame(trainee, result);
        InOrder order = inOrder(authenticationService, traineeService);
        order.verify(authenticationService).validateTraineeCredentials(CREDENTIALS);
        order.verify(traineeService).updateByUsername(USERNAME, trainee);
    }

    @Test
    void activateDeactivateTraineeDelegatesToService() {
        facade.activateDeactivateTrainee(CREDENTIALS, false);

        InOrder order = inOrder(authenticationService, userAccountService);
        order.verify(authenticationService).validateTraineeCredentials(CREDENTIALS);
        order.verify(userAccountService).activateDeactivate(USERNAME, false);
    }

    @Test
    void activateDeactivateTrainerDelegatesToService() {
        facade.activateDeactivateTrainer(CREDENTIALS, false);

        InOrder order = inOrder(authenticationService, userAccountService);
        order.verify(authenticationService).validateTrainerCredentials(CREDENTIALS);
        order.verify(userAccountService).activateDeactivate(USERNAME, false);
    }

    @Test
    void deleteTraineeDelegatesToService() {
        facade.deleteTrainee(CREDENTIALS);

        InOrder order = inOrder(authenticationService, traineeService);
        order.verify(authenticationService).validateTraineeCredentials(CREDENTIALS);
        order.verify(traineeService).deleteByUsername(USERNAME);
    }

    @Test
    void getTraineeTrainingsDelegatesToService() {
        List<Training> trainings = List.of(new Training());
        TraineeTrainingCriteria criteria = new TraineeTrainingCriteria(FROM, TO, TRAINER_NAME, TRAINING_TYPE);
        when(trainingService.getTraineeTrainings(USERNAME, criteria)).thenReturn(trainings);

        List<Training> result = facade.getTraineeTrainings(CREDENTIALS, criteria);

        assertSame(trainings, result);
        InOrder order = inOrder(authenticationService, trainingService);
        order.verify(authenticationService).validateTraineeCredentials(CREDENTIALS);
        order.verify(trainingService).getTraineeTrainings(USERNAME, criteria);
    }

    @Test
    void getTrainerTrainingsDelegatesToService() {
        List<Training> trainings = List.of(new Training());
        TrainerTrainingCriteria criteria = new TrainerTrainingCriteria(FROM, TO, TRAINEE_NAME);
        when(trainingService.getTrainerTrainings(USERNAME, criteria)).thenReturn(trainings);

        List<Training> result = facade.getTrainerTrainings(CREDENTIALS, criteria);

        assertSame(trainings, result);
        InOrder order = inOrder(authenticationService, trainingService);
        order.verify(authenticationService).validateTrainerCredentials(CREDENTIALS);
        order.verify(trainingService).getTrainerTrainings(USERNAME, criteria);
    }

    @Test
    void addTrainingDelegatesToService() {
        Training training = new Training();
        when(trainingService.createForTrainer(USERNAME, training)).thenReturn(training);

        Training result = facade.addTraining(CREDENTIALS, training);

        assertSame(training, result);
        InOrder order = inOrder(authenticationService, trainingService);
        order.verify(authenticationService).validateTrainerCredentials(CREDENTIALS);
        order.verify(trainingService).createForTrainer(USERNAME, training);
    }

    @Test
    void getUnassignedTrainersForTraineeDelegatesToService() {
        List<Trainer> trainers = List.of(new Trainer());
        when(trainerService.getUnassignedTrainersForTrainee(USERNAME)).thenReturn(trainers);

        List<Trainer> result = facade.getUnassignedTrainersForTrainee(CREDENTIALS);

        assertSame(trainers, result);
        InOrder order = inOrder(authenticationService, trainerService);
        order.verify(authenticationService).validateTraineeCredentials(CREDENTIALS);
        order.verify(trainerService).getUnassignedTrainersForTrainee(USERNAME);
    }

    @Test
    void updateTraineeTrainersListDelegatesToService() {
        List<String> usernames = List.of(ASSIGNED_TRAINER_USERNAME);
        List<Trainer> trainers = List.of(new Trainer());
        when(traineeService.updateTraineeTrainersList(USERNAME, usernames)).thenReturn(trainers);

        List<Trainer> result = facade.updateTraineeTrainersList(CREDENTIALS, usernames);

        assertSame(trainers, result);
        InOrder order = inOrder(authenticationService, traineeService);
        order.verify(authenticationService).validateTraineeCredentials(CREDENTIALS);
        order.verify(traineeService).updateTraineeTrainersList(USERNAME, usernames);
    }

    @Test
    void invalidCredentialsPreventTrainingCreation() {
        Training training = new Training();
        doThrow(new AuthenticationException(INVALID_CREDENTIALS_MESSAGE))
                .when(authenticationService).validateTrainerCredentials(CREDENTIALS);

        assertThrows(AuthenticationException.class, () -> facade.addTraining(CREDENTIALS, training));
        verifyNoInteractions(trainingService);
    }

    @Test
    void requireOwnerAllowsMatchingUserAndRejectsMismatchWithAccessDenied() {
        assertDoesNotThrow(() -> facade.requireOwner(CREDENTIALS, USERNAME));
        verifyNoInteractions(authenticationService);

        assertThrows(AccessDeniedException.class, () -> facade.requireOwner(CREDENTIALS, ASSIGNED_TRAINER_USERNAME));
        verify(authenticationService).validateCredentials(CREDENTIALS);
    }
}
