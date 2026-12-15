package com.author.crm.application.facade;

import com.author.crm.domain.exception.AccessDeniedException;
import com.author.crm.domain.model.Credentials;
import com.author.crm.domain.model.Trainee;
import com.author.crm.domain.model.TraineeTrainingCriteria;
import com.author.crm.domain.model.Trainer;
import com.author.crm.domain.model.TrainerTrainingCriteria;
import com.author.crm.domain.model.Training;
import com.author.crm.domain.model.TrainingType;
import com.author.crm.application.service.AuthenticationService;
import com.author.crm.application.service.TraineeService;
import com.author.crm.application.service.TrainerService;
import com.author.crm.application.service.TrainingService;
import com.author.crm.application.service.TrainingTypeService;
import com.author.crm.application.service.UserAccountService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Component
@Transactional(readOnly = true)
public class Facade {
    private static final String OWNER_REQUIRED = "The requested username must match the authenticated account";

    private final TraineeService traineeService;
    private final TrainerService trainerService;
    private final TrainingService trainingService;
    private final TrainingTypeService trainingTypeService;
    private final AuthenticationService authenticationService;
    private final UserAccountService userAccountService;

    @Autowired
    public Facade(TraineeService traineeService,
                  TrainerService trainerService,
                  TrainingService trainingService,
                  TrainingTypeService trainingTypeService,
                  AuthenticationService authenticationService,
                  UserAccountService userAccountService) {
        this.traineeService = traineeService;
        this.trainerService = trainerService;
        this.trainingService = trainingService;
        this.trainingTypeService = trainingTypeService;
        this.authenticationService = authenticationService;
        this.userAccountService = userAccountService;
    }

    @Transactional
    public Trainer createTrainer(Trainer trainer) {
        return trainerService.create(trainer);
    }

    @Transactional
    public Trainer createTrainer(Trainer trainer, Long specializationId) {
        trainer.setSpecialization(trainingTypeService.getById(specializationId));

        return trainerService.create(trainer);
    }

    @Transactional
    public Trainee createTrainee(Trainee trainee) {
        return traineeService.create(trainee);
    }

    public boolean matchTraineeCredentials(Credentials credentials) {
        return authenticationService.authenticateTrainee(credentials);
    }

    public boolean matchTrainerCredentials(Credentials credentials) {
        return authenticationService.authenticateTrainer(credentials);
    }

    public void login(String username, String password) {
        authenticationService.validateCredentials(new Credentials(username, password));
    }

    @Transactional(propagation = Propagation.SUPPORTS, readOnly = true)
    public void requireOwner(Credentials credentials, String requestedUsername) {
        if (!credentials.username().equals(requestedUsername)) {
            authenticationService.validateCredentials(credentials);

            throw new AccessDeniedException(OWNER_REQUIRED);
        }
    }

    @Transactional
    public void changePassword(Credentials credentials, String newPassword) {
        userAccountService.changePassword(credentials, newPassword);
    }

    public Trainer selectTrainerProfile(Credentials credentials) {
        authenticationService.validateTrainerCredentials(credentials);

        return trainerService.selectByUsername(credentials.username());
    }

    public Trainee selectTraineeProfile(Credentials credentials) {
        authenticationService.validateTraineeCredentials(credentials);

        return traineeService.selectByUsername(credentials.username());
    }

    @Transactional
    public Trainer updateTrainer(Credentials credentials, Trainer trainer) {
        authenticationService.validateTrainerCredentials(credentials);

        return trainerService.updateByUsername(credentials.username(), trainer);
    }

    @Transactional
    public Trainee updateTrainee(Credentials credentials, Trainee trainee) {
        authenticationService.validateTraineeCredentials(credentials);

        return traineeService.updateByUsername(credentials.username(), trainee);
    }

    @Transactional
    public void activateDeactivateTrainee(Credentials credentials, boolean active) {
        authenticationService.validateTraineeCredentials(credentials);
        userAccountService.activateDeactivate(credentials.username(), active);
    }

    @Transactional
    public void activateDeactivateTrainer(Credentials credentials, boolean active) {
        authenticationService.validateTrainerCredentials(credentials);
        userAccountService.activateDeactivate(credentials.username(), active);
    }

    @Transactional
    public void deleteTrainee(Credentials credentials) {
        authenticationService.validateTraineeCredentials(credentials);
        traineeService.deleteByUsername(credentials.username());
    }

    public List<Training> getTraineeTrainings(Credentials credentials, TraineeTrainingCriteria criteria) {
        authenticationService.validateTraineeCredentials(credentials);

        return trainingService.getTraineeTrainings(credentials.username(), criteria);
    }

    public List<Training> getTrainerTrainings(Credentials credentials, TrainerTrainingCriteria criteria) {
        authenticationService.validateTrainerCredentials(credentials);

        return trainingService.getTrainerTrainings(credentials.username(), criteria);
    }

    @Transactional
    public Training addTraining(Credentials credentials, Training training) {
        authenticationService.validateTrainerCredentials(credentials);

        return trainingService.createForTrainer(credentials.username(), training);
    }

    public List<Trainer> getUnassignedTrainersForTrainee(Credentials credentials) {
        authenticationService.validateTraineeCredentials(credentials);

        return trainerService.getUnassignedTrainersForTrainee(credentials.username());
    }

    @Transactional
    public List<Trainer> updateTraineeTrainersList(Credentials credentials, List<String> trainerUsernames) {
        authenticationService.validateTraineeCredentials(credentials);

        return traineeService.updateTraineeTrainersList(credentials.username(), trainerUsernames);
    }

    public Map<TrainingType, Long> getTrainingTypes(Credentials credentials) {
        authenticationService.validateCredentials(credentials);

        return trainingTypeService.selectAllWithIds();
    }
}
