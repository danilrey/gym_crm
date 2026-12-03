package com.author.crm.facade;

import com.author.crm.model.Trainee;
import com.author.crm.model.Trainer;
import com.author.crm.model.Training;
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

    public boolean matchTraineeCredentials(String username, String password) {
        return authenticationService.authenticateTrainee(username, password);
    }

    public boolean matchTrainerCredentials(String username, String password) {
        return authenticationService.authenticateTrainer(username, password);
    }

    public Trainer selectTrainerProfile(String username, String password) {
        authenticationService.validateTrainerCredentials(username, password);

        return trainerService.selectByUsername(username);
    }

    public Trainee selectTraineeProfile(String username, String password) {
        authenticationService.validateTraineeCredentials(username, password);

        return traineeService.selectByUsername(username);
    }

    public boolean changeTraineePassword(String username, String oldPassword, String newPassword) {
        authenticationService.validateTraineeCredentials(username, oldPassword);

        return traineeService.changePassword(username, oldPassword, newPassword);
    }

    public boolean changeTrainerPassword(String username, String oldPassword, String newPassword) {
        authenticationService.validateTrainerCredentials(username, oldPassword);

        return trainerService.changePassword(username, oldPassword, newPassword);
    }

    public Trainer updateTrainer(String username, String password, Trainer trainer) {
        authenticationService.validateTrainerCredentials(username, password);

        return trainerService.update(trainer);
    }

    public Trainee updateTrainee(String username, String password, Trainee trainee) {
        authenticationService.validateTraineeCredentials(username, password);

        return traineeService.update(trainee);
    }

    public boolean activateDeactivateTrainee(String username, String password, boolean active) {
        authenticationService.validateTraineeCredentials(username, password);

        return traineeService.activateDeactivate(username, active);
    }

    public boolean activateDeactivateTrainer(String username, String password, boolean active) {
        authenticationService.validateTrainerCredentials(username, password);

        return trainerService.activateDeactivate(username, active);
    }

    public void deleteTrainee(String username, String password) {
        authenticationService.validateTraineeCredentials(username, password);
        traineeService.deleteByUsername(username);
    }

    public List<Training> getTraineeTrainings(String username, String password, LocalDate fromDate, LocalDate toDate, String trainerName, String trainingType) {
        authenticationService.validateTraineeCredentials(username, password);

        return trainingService.getTraineeTrainings(username, fromDate, toDate, trainerName, trainingType);
    }

    public List<Training> getTrainerTrainings(String username, String password, LocalDate fromDate, LocalDate toDate, String traineeName) {
        authenticationService.validateTrainerCredentials(username, password);

        return trainingService.getTrainerTrainings(username, fromDate, toDate, traineeName);
    }

    public Training addTraining(String username, String password, Training training) {
        authenticationService.validateCredentials(username, password);

        return trainingService.create(training);
    }

    public List<Trainer> getUnassignedTrainersForTrainee(String username, String password) {
        authenticationService.validateTraineeCredentials(username, password);

        return trainerService.getUnassignedTrainersForTrainee(username);
    }

    public List<Trainer> updateTraineeTrainersList(String username, String password, List<String> trainerUsernames) {
        authenticationService.validateTraineeCredentials(username, password);

        return traineeService.updateTraineeTrainersList(username, trainerUsernames);
    }
}
