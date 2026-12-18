package com.author.crm.application.workload;

import com.author.crm.domain.model.Trainer;
import com.author.crm.domain.model.Training;
import com.author.crm.domain.model.User;

import java.time.LocalDate;
import java.util.Objects;

public record TrainerWorkloadEvent(
        String trainerUsername,
        String trainerFirstName,
        String trainerLastName,
        boolean isActive,
        LocalDate trainingDate,
        int trainingDuration,
        WorkloadActionType actionType) {

    private static final String TRAINER_USERNAME_MUST_NOT_BE_NULL_MESSAGE = "trainerUsername must not be null";
    private static final String TRAINING_DATE_MUST_NOT_BE_NULL_MESSAGE = "trainingDate must not be null";
    private static final String ACTION_TYPE_MUST_NOT_BE_NULL_MESSAGE = "actionType must not be null";
    private static final String TRAINING_MUST_NOT_BE_NULL_MESSAGE = "training must not be null";
    private static final String TRAINING_TRAINER_MUST_NOT_BE_NULL_MESSAGE = "training trainer must not be null";
    private static final String TRAINER_USER_MUST_NOT_BE_NULL_MESSAGE = "trainer user must not be null";

    public TrainerWorkloadEvent {
        Objects.requireNonNull(trainerUsername, TRAINER_USERNAME_MUST_NOT_BE_NULL_MESSAGE);
        Objects.requireNonNull(trainingDate, TRAINING_DATE_MUST_NOT_BE_NULL_MESSAGE);
        Objects.requireNonNull(actionType, ACTION_TYPE_MUST_NOT_BE_NULL_MESSAGE);
    }

    public static TrainerWorkloadEvent from(Training training, WorkloadActionType actionType) {
        Objects.requireNonNull(training, TRAINING_MUST_NOT_BE_NULL_MESSAGE);
        Objects.requireNonNull(actionType, ACTION_TYPE_MUST_NOT_BE_NULL_MESSAGE);

        Trainer trainer = Objects.requireNonNull(training.getTrainer(), TRAINING_TRAINER_MUST_NOT_BE_NULL_MESSAGE);
        User trainerUser = Objects.requireNonNull(trainer.getUser(), TRAINER_USER_MUST_NOT_BE_NULL_MESSAGE);

        return new TrainerWorkloadEvent(
                trainerUser.getUsername(),
                trainerUser.getFirstName(),
                trainerUser.getLastName(),
                trainerUser.isActive(),
                training.getDate(),
                training.getDuration(),
                actionType
        );
    }
}
