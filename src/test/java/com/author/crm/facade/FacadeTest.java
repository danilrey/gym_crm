package com.author.crm.facade;

import com.author.crm.application.facade.Facade;
import com.author.crm.application.security.AuthenticationService;
import com.author.crm.application.service.TraineeService;
import com.author.crm.application.service.TrainerService;
import com.author.crm.application.service.TrainingService;
import com.author.crm.application.service.TrainingTypeService;
import com.author.crm.application.service.UserAccountService;
import com.author.crm.domain.exception.AccessDeniedException;
import com.author.crm.domain.exception.AuthenticationException;
import com.author.crm.domain.model.Credentials;
import com.author.crm.domain.model.Trainee;
import com.author.crm.domain.model.TraineeTrainingCriteria;
import com.author.crm.domain.model.Trainer;
import com.author.crm.domain.model.TrainerTrainingCriteria;
import com.author.crm.domain.model.Training;
import com.author.crm.domain.model.TrainingType;
import com.author.crm.domain.model.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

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
    private static final String JWT_TOKEN = "jwt.token.value";
    private static final Credentials CREDENTIALS = new Credentials(USERNAME, PASSWORD);
    private static final LocalDate FROM = LocalDate.of(2026, 1, 1);
    private static final LocalDate TO = LocalDate.of(2026, 1, 31);
    private static final long SPECIALIZATION_ID = 1L;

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
        when(trainingTypeService.getById(SPECIALIZATION_ID)).thenReturn(TrainingType.YOGA);
        when(trainerService.create(trainer)).thenReturn(trainer);

        Trainer result = facade.createTrainer(trainer, SPECIALIZATION_ID);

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
    void issueTokenDelegatesToAuthenticationService() {
        when(authenticationService.issueToken(USERNAME, UserRole.TRAINEE)).thenReturn(JWT_TOKEN);

        String token = facade.issueToken(USERNAME, UserRole.TRAINEE);

        assertEquals(JWT_TOKEN, token);
        verify(authenticationService).issueToken(USERNAME, UserRole.TRAINEE);
    }

    @Test
    void getTrainingTypesDelegatesToService() {
        Map<TrainingType, Long> types = Map.of(TrainingType.YOGA, SPECIALIZATION_ID);
        when(trainingTypeService.selectAllWithIds()).thenReturn(types);

        Map<TrainingType, Long> result = facade.getTrainingTypes();

        assertSame(types, result);
        verify(trainingTypeService).selectAllWithIds();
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
    void loginDelegatesToAuthenticationServiceAndReturnsToken() {
        when(authenticationService.authenticate(USERNAME, PASSWORD)).thenReturn(JWT_TOKEN);

        String result = facade.login(USERNAME, PASSWORD);

        assertEquals(JWT_TOKEN, result);
        verify(authenticationService).authenticate(USERNAME, PASSWORD);
    }

    @Test
    void selectTrainerProfileDelegatesToService() {
        Trainer trainer = new Trainer();
        when(trainerService.selectByUsername(USERNAME)).thenReturn(trainer);

        Trainer result = facade.selectTrainerProfile(USERNAME);

        assertSame(trainer, result);
        verify(trainerService).selectByUsername(USERNAME);
    }

    @Test
    void selectTraineeProfileDelegatesToService() {
        Trainee trainee = new Trainee();
        when(traineeService.selectByUsername(USERNAME)).thenReturn(trainee);

        Trainee result = facade.selectTraineeProfile(USERNAME);

        assertSame(trainee, result);
        verify(traineeService).selectByUsername(USERNAME);
    }

    @Test
    void updateTrainerDelegatesToService() {
        Trainer trainer = new Trainer();
        when(trainerService.updateByUsername(USERNAME, trainer)).thenReturn(trainer);

        Trainer result = facade.updateTrainer(USERNAME, trainer);

        assertSame(trainer, result);
        verify(trainerService).updateByUsername(USERNAME, trainer);
    }

    @Test
    void updateTraineeDelegatesToService() {
        Trainee trainee = new Trainee();
        when(traineeService.updateByUsername(USERNAME, trainee)).thenReturn(trainee);

        Trainee result = facade.updateTrainee(USERNAME, trainee);

        assertSame(trainee, result);
        verify(traineeService).updateByUsername(USERNAME, trainee);
    }

    @Test
    void activateDeactivateTraineeDelegatesToService() {
        facade.activateDeactivateTrainee(USERNAME, false);

        verify(userAccountService).activateDeactivate(USERNAME, false);
    }

    @Test
    void activateDeactivateTrainerDelegatesToService() {
        facade.activateDeactivateTrainer(USERNAME, false);

        verify(userAccountService).activateDeactivate(USERNAME, false);
    }

    @Test
    void deleteTraineeDelegatesToService() {
        facade.deleteTrainee(USERNAME);

        verify(traineeService).deleteByUsername(USERNAME);
    }

    @Test
    void getTraineeTrainingsDelegatesToService() {
        List<Training> trainings = List.of(new Training());
        TraineeTrainingCriteria criteria = new TraineeTrainingCriteria(FROM, TO, TRAINER_NAME, TRAINING_TYPE);
        when(trainingService.getTraineeTrainings(USERNAME, criteria)).thenReturn(trainings);

        List<Training> result = facade.getTraineeTrainings(USERNAME, criteria);

        assertSame(trainings, result);
        verify(trainingService).getTraineeTrainings(USERNAME, criteria);
    }

    @Test
    void getTrainerTrainingsDelegatesToService() {
        List<Training> trainings = List.of(new Training());
        TrainerTrainingCriteria criteria = new TrainerTrainingCriteria(FROM, TO, TRAINEE_NAME);
        when(trainingService.getTrainerTrainings(USERNAME, criteria)).thenReturn(trainings);

        List<Training> result = facade.getTrainerTrainings(USERNAME, criteria);

        assertSame(trainings, result);
        verify(trainingService).getTrainerTrainings(USERNAME, criteria);
    }

    @Test
    void addTrainingDelegatesToService() {
        Training training = new Training();
        when(trainingService.createForTrainer(USERNAME, training)).thenReturn(training);

        Training result = facade.addTraining(USERNAME, training);

        assertSame(training, result);
        verify(trainingService).createForTrainer(USERNAME, training);
    }

    @Test
    void deleteTrainingDelegatesToService() {
        facade.deleteTraining(USERNAME, SPECIALIZATION_ID);

        verify(trainingService).deleteForTrainer(USERNAME, SPECIALIZATION_ID);
    }

    @Test
    void getUnassignedTrainersForTraineeDelegatesToService() {
        List<Trainer> trainers = List.of(new Trainer());
        when(trainerService.getUnassignedTrainersForTrainee(USERNAME)).thenReturn(trainers);

        List<Trainer> result = facade.getUnassignedTrainersForTrainee(USERNAME);

        assertSame(trainers, result);
        verify(trainerService).getUnassignedTrainersForTrainee(USERNAME);
    }

    @Test
    void updateTraineeTrainersListDelegatesToService() {
        List<String> usernames = List.of(ASSIGNED_TRAINER_USERNAME);
        List<Trainer> trainers = List.of(new Trainer());
        when(traineeService.updateTraineeTrainersList(USERNAME, usernames)).thenReturn(trainers);

        List<Trainer> result = facade.updateTraineeTrainersList(USERNAME, usernames);

        assertSame(trainers, result);
        verify(traineeService).updateTraineeTrainersList(USERNAME, usernames);
    }

    @Test
    void requireOwnerAllowsMatchingUserAndRejectsMismatchWithAccessDenied() {
        assertDoesNotThrow(() -> facade.requireOwner(USERNAME, USERNAME));
        assertThrows(AccessDeniedException.class, () -> facade.requireOwner(USERNAME, ASSIGNED_TRAINER_USERNAME));
        assertThrows(AccessDeniedException.class, () -> facade.requireOwner(null, USERNAME));
    }
}
