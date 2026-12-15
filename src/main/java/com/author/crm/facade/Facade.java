package com.author.crm.facade;

import com.author.crm.model.Credentials;
import com.author.crm.model.Trainee;
import com.author.crm.model.Trainer;
import com.author.crm.model.Training;
import com.author.crm.model.TrainingCriteria;
import com.author.crm.service.AuthenticationService;
import com.author.crm.service.TraineeService;
import com.author.crm.service.TrainerService;
import com.author.crm.service.TrainingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

@Component
public class Facade {
    private final TraineeService traineeService;
    private final TrainerService trainerService;
    private final TrainingService trainingService;
    private final AuthenticationService authenticationService;

    @Autowired
    public Facade(TraineeService traineeService,
                  TrainerService trainerService,
                  TrainingService trainingService,
                  AuthenticationService authenticationService) {
        this.traineeService = traineeService;
        this.trainerService = trainerService;
        this.trainingService = trainingService;
        this.authenticationService = authenticationService;
    }

    public Trainer createTrainer(Trainer trainer) {
        return trainerService.create(trainer);
    }

    public Trainee createTrainee(Trainee trainee) {
        return traineeService.create(trainee);
    }

    public boolean matchTraineeCredentials(Credentials credentials) {
        return authenticationService.authenticateTrainee(credentials);
    }

    public boolean matchTrainerCredentials(Credentials credentials) {
        return authenticationService.authenticateTrainer(credentials);
    }

    public Trainer selectTrainerProfile(Credentials credentials) {
        authenticationService.validateTrainerCredentials(credentials);

        return trainerService.selectByUsername(credentials.username());
    }

    public Trainee selectTraineeProfile(Credentials credentials) {
        authenticationService.validateTraineeCredentials(credentials);

        return traineeService.selectByUsername(credentials.username());
    }

    public boolean changeTraineePassword(Credentials credentials, String newPassword) {
        authenticationService.validateTraineeCredentials(credentials);

        return traineeService.changePassword(credentials.username(), credentials.password(), newPassword);
    }

    public boolean changeTrainerPassword(Credentials credentials, String newPassword) {
        authenticationService.validateTrainerCredentials(credentials);

        return trainerService.changePassword(credentials.username(), credentials.password(), newPassword);
    }

    public Trainer updateTrainer(Credentials credentials, Trainer trainer) {
        authenticationService.validateTrainerCredentials(credentials);

        return trainerService.updateByUsername(credentials.username(), trainer);
    }

    public Trainee updateTrainee(Credentials credentials, Trainee trainee) {
        authenticationService.validateTraineeCredentials(credentials);

        return traineeService.updateByUsername(credentials.username(), trainee);
    }

    public boolean activateDeactivateTrainee(Credentials credentials, boolean active) {
        authenticationService.validateTraineeCredentials(credentials);

        return traineeService.activateDeactivate(credentials.username(), active);
    }

    public boolean activateDeactivateTrainer(Credentials credentials, boolean active) {
        authenticationService.validateTrainerCredentials(credentials);

        return trainerService.activateDeactivate(credentials.username(), active);
    }

    public void deleteTrainee(Credentials credentials) {
        authenticationService.validateTraineeCredentials(credentials);
        traineeService.deleteByUsername(credentials.username());
    }

    public List<Training> getTraineeTrainings(Credentials credentials, TrainingCriteria criteria) {
        authenticationService.validateTraineeCredentials(credentials);

        return trainingService.getTraineeTrainings(credentials.username(), criteria.fromDate(), criteria.toDate(),
                criteria.trainerName(), criteria.trainingTypeName());
    }

    public List<Training> getTrainerTrainings(Credentials credentials, LocalDate fromDate, LocalDate toDate, String traineeName) {
        authenticationService.validateTrainerCredentials(credentials);

        return trainingService.getTrainerTrainings(credentials.username(), fromDate, toDate, traineeName);
    }

    public Training addTraining(Credentials credentials, Training training) {
        authenticationService.validateTrainerCredentials(credentials);

        return trainingService.createForTrainer(credentials.username(), training);
    }

    public List<Trainer> getUnassignedTrainersForTrainee(Credentials credentials) {
        authenticationService.validateTraineeCredentials(credentials);

        return trainerService.getUnassignedTrainersForTrainee(credentials.username());
    }

    public List<Trainer> updateTraineeTrainersList(Credentials credentials, List<String> trainerUsernames) {
        authenticationService.validateTraineeCredentials(credentials);

        return traineeService.updateTraineeTrainersList(credentials.username(), trainerUsernames);
    }
}
