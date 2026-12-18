package com.author.crm.presentation.mapper;

import com.author.crm.domain.exception.ValidationException;
import com.author.crm.domain.model.Credentials;
import com.author.crm.domain.model.Trainee;
import com.author.crm.domain.model.Trainer;
import com.author.crm.domain.model.Training;
import com.author.crm.domain.model.TrainingType;
import com.author.crm.domain.model.User;
import com.author.crm.presentation.dto.RestRequests;
import com.author.crm.presentation.dto.RestResponses;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public final class RestMapper {
    private static final String FULL_NAME = "%s %s";
    private static final String UNKNOWN_TRAINING_TYPE_TEMPLATE = "Unknown training type: %s";
    private static final String TOKEN_TYPE_BEARER = "Bearer";

    private RestMapper() {
    }

    public static TrainingType toTrainingType(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return TrainingType.fromRequest(value)
                .orElseThrow(() -> new ValidationException(UNKNOWN_TRAINING_TYPE_TEMPLATE.formatted(value)));
    }

    public static Credentials toCredentials(RestRequests.PasswordChange request) {
        return new Credentials(request.username(), request.oldPassword());
    }

    public static Trainee toTrainee(RestRequests.TraineeRegistration request) {
        return new Trainee(null, request.firstName(), request.lastName(), null, null, true,
                request.dateOfBirth(), request.address());
    }

    public static Trainee toTrainee(RestRequests.TraineeUpdate request) {
        return new Trainee(null, request.firstName(), request.lastName(), request.username(), null,
                request.isActive(), request.dateOfBirth(), request.address());
    }

    public static Trainer toTrainer(RestRequests.TrainerRegistration request) {
        return new Trainer(null, request.firstName(), request.lastName(), null, null, true, null);
    }

    public static Trainer toTrainer(RestRequests.TrainerUpdate request) {
        return new Trainer(null, request.firstName(), request.lastName(), request.username(), null,
                request.isActive(), null);
    }

    public static Training toTraining(RestRequests.TrainingCreation request) {
        Trainee trainee = new Trainee();
        trainee.getUser().setUsername(request.traineeUsername());
        Trainer trainer = new Trainer();
        trainer.getUser().setUsername(request.trainerUsername());

        return new Training(trainee, trainer, request.trainingName(), null, request.trainingDate(),
                request.trainingDuration());
    }

    public static List<String> toTrainerUsernames(RestRequests.TrainerListUpdate request) {
        return request.trainers().stream().map(RestRequests.TrainerAssignment::trainerUsername).toList();
    }

    public static RestResponses.Credentials credentials(User user, String token) {
        return new RestResponses.Credentials(user.getUsername(), user.getPassword(), token, TOKEN_TYPE_BEARER);
    }

    public static RestResponses.AuthToken authToken(String token) {
        return new RestResponses.AuthToken(token, TOKEN_TYPE_BEARER);
    }

    public static List<RestResponses.TrainingTypeReference> trainingTypes(Map<TrainingType, Long> types) {
        return types.entrySet().stream()
                .map(entry -> new RestResponses.TrainingTypeReference(entry.getValue(), entry.getKey().getDisplayName()))
                .toList();
    }

    public static List<RestResponses.TrainerSummary> trainers(Collection<Trainer> trainers) {
        return trainers.stream().map(RestMapper::trainerSummary).toList();
    }

    private static RestResponses.TrainerSummary trainerSummary(Trainer trainer) {
        User trainerUser = trainer.getUser();

        return new RestResponses.TrainerSummary(trainerUser.getUsername(), trainerUser.getFirstName(),
                trainerUser.getLastName(), trainingTypeName(trainer.getSpecialization()));
    }

    private static List<RestResponses.TraineeSummary> trainees(List<Trainee> trainees) {
        return trainees.stream().map(Trainee::getUser)
                .map(traineeUser -> new RestResponses.TraineeSummary(traineeUser.getUsername(),
                        traineeUser.getFirstName(), traineeUser.getLastName()))
                .toList();
    }

    public static RestResponses.TraineeProfile traineeProfile(Trainee trainee) {
        User traineeUser = trainee.getUser();

        return new RestResponses.TraineeProfile(traineeUser.getFirstName(), traineeUser.getLastName(),
                trainee.getDateOfBirth(), trainee.getAddress(), traineeUser.isActive(), trainers(trainee.getTrainers()));
    }

    public static RestResponses.UpdatedTrainee updatedTrainee(Trainee trainee) {
        User traineeUser = trainee.getUser();

        return new RestResponses.UpdatedTrainee(traineeUser.getUsername(), traineeUser.getFirstName(),
                traineeUser.getLastName(), trainee.getDateOfBirth(), trainee.getAddress(),
                traineeUser.isActive(), trainers(trainee.getTrainers()));
    }

    public static RestResponses.TrainerProfile trainerProfile(Trainer trainer) {
        User trainerUser = trainer.getUser();

        return new RestResponses.TrainerProfile(trainerUser.getFirstName(), trainerUser.getLastName(),
                trainingTypeName(trainer.getSpecialization()), trainerUser.isActive(), trainees(trainer.getTrainees()));
    }

    public static RestResponses.UpdatedTrainer updatedTrainer(Trainer trainer) {
        User trainerUser = trainer.getUser();

        return new RestResponses.UpdatedTrainer(trainerUser.getUsername(), trainerUser.getFirstName(),
                trainerUser.getLastName(), trainingTypeName(trainer.getSpecialization()), trainerUser.isActive(),
                trainees(trainer.getTrainees()));
    }

    public static RestResponses.TraineeTraining traineeTraining(Training training) {
        return new RestResponses.TraineeTraining(training.getName(), training.getDate(),
                trainingTypeName(training.getType()), training.getDuration(), fullName(training.getTrainer().getUser()));
    }

    public static RestResponses.TrainerTraining trainerTraining(Training training) {
        return new RestResponses.TrainerTraining(training.getName(), training.getDate(),
                trainingTypeName(training.getType()), training.getDuration(), fullName(training.getTrainee().getUser()));
    }

    private static String trainingTypeName(TrainingType type) {
        return type != null ? type.getDisplayName() : null;
    }

    private static String fullName(User user) {
        return FULL_NAME.formatted(user.getFirstName(), user.getLastName());
    }
}
