package com.author.crm.application.facade;

import com.author.crm.application.security.AuthenticationService;
import com.author.crm.application.service.TraineeService;
import com.author.crm.application.service.TrainerService;
import com.author.crm.application.service.TrainingService;
import com.author.crm.application.service.TrainingTypeService;
import com.author.crm.application.service.UserAccountService;
import com.author.crm.domain.exception.AccessDeniedException;
import com.author.crm.domain.model.Credentials;
import com.author.crm.domain.model.Trainee;
import com.author.crm.domain.model.TraineeTrainingCriteria;
import com.author.crm.domain.model.Trainer;
import com.author.crm.domain.model.TrainerTrainingCriteria;
import com.author.crm.domain.model.Training;
import com.author.crm.domain.model.TrainingType;
import com.author.crm.domain.model.UserRole;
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

    @Transactional(propagation = Propagation.SUPPORTS, readOnly = true)
    public String issueToken(String username, UserRole role) {
        return authenticationService.issueToken(username, role);
    }

    public String login(String username, String password) {
        return authenticationService.authenticate(username, password);
    }

    @Transactional(propagation = Propagation.SUPPORTS, readOnly = true)
    public void requireOwner(String authenticatedUsername, String requestedUsername) {
        if (authenticatedUsername == null || !authenticatedUsername.equals(requestedUsername)) {
            throw new AccessDeniedException(OWNER_REQUIRED);
        }
    }

    @Transactional
    public void changePassword(Credentials credentials, String newPassword) {
        userAccountService.changePassword(credentials, newPassword);
    }

    public Trainer selectTrainerProfile(String username) {
        return trainerService.selectByUsername(username);
    }

    public Trainee selectTraineeProfile(String username) {
        return traineeService.selectByUsername(username);
    }

    @Transactional
    public Trainer updateTrainer(String username, Trainer trainer) {
        return trainerService.updateByUsername(username, trainer);
    }

    @Transactional
    public Trainee updateTrainee(String username, Trainee trainee) {
        return traineeService.updateByUsername(username, trainee);
    }

    @Transactional
    public void activateDeactivateTrainee(String username, boolean active) {
        userAccountService.activateDeactivate(username, active);
    }

    @Transactional
    public void activateDeactivateTrainer(String username, boolean active) {
        userAccountService.activateDeactivate(username, active);
    }

    @Transactional
    public void deleteTrainee(String username) {
        traineeService.deleteByUsername(username);
    }

    public List<Training> getTraineeTrainings(String username, TraineeTrainingCriteria criteria) {
        return trainingService.getTraineeTrainings(username, criteria);
    }

    public List<Training> getTrainerTrainings(String username, TrainerTrainingCriteria criteria) {
        return trainingService.getTrainerTrainings(username, criteria);
    }

    @Transactional
    public Training addTraining(String username, Training training) {
        return trainingService.createForTrainer(username, training);
    }

    @Transactional
    public void deleteTraining(String username, Long trainingId) {
        trainingService.deleteForTrainer(username, trainingId);
    }

    public List<Trainer> getUnassignedTrainersForTrainee(String username) {
        return trainerService.getUnassignedTrainersForTrainee(username);
    }

    @Transactional
    public List<Trainer> updateTraineeTrainersList(String username, List<String> trainerUsernames) {
        return traineeService.updateTraineeTrainersList(username, trainerUsernames);
    }

    public Map<TrainingType, Long> getTrainingTypes() {
        return trainingTypeService.selectAllWithIds();
    }
}
