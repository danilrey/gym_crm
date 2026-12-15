package com.author.crm.util;

import com.author.crm.exception.AuthenticationException;
import com.author.crm.exception.ValidationException;
import com.author.crm.model.Trainee;
import com.author.crm.model.Trainer;
import com.author.crm.model.Training;
import com.author.crm.model.TrainingType;
import com.author.crm.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;

public final class ValidationUtils {
    private static final Logger LOG = LoggerFactory.getLogger(ValidationUtils.class);
    private static final String TRAINER_PROFILE_REQUIRED = "Trainer profile cannot be null";
    private static final String TRAINER_FIRST_NAME_REQUIRED = "Trainer first name is required";
    private static final String TRAINER_LAST_NAME_REQUIRED = "Trainer last name is required";
    private static final String TRAINER_SPECIALIZATION_REQUIRED = "Trainer specialization is required";
    private static final String TRAINER_ID_OR_USERNAME_REQUIRED = "Trainer ID or username is required for update";
    private static final String TRAINEE_PROFILE_REQUIRED = "Trainee profile cannot be null";
    private static final String TRAINEE_FIRST_NAME_REQUIRED = "Trainee first name is required";
    private static final String TRAINEE_LAST_NAME_REQUIRED = "Trainee last name is required";
    private static final String TRAINEE_ID_OR_USERNAME_REQUIRED = "Trainee ID or username is required for update";
    private static final String TRAINING_REQUIRED = "Training cannot be null";
    private static final String TRAINING_NAME_REQUIRED = "Training name is required";
    private static final String TRAINING_DATE_REQUIRED = "Training date is required";
    private static final String TRAINING_DURATION_MUST_BE_POSITIVE = "Training duration must be a positive number";
    private static final String TRAINEE_REQUIRED_FOR_TRAINING = "Trainee is required for training";
    private static final String TRAINER_REQUIRED_FOR_TRAINING = "Trainer is required for training";
    private static final String PASSWORD_REQUIRED = "Password cannot be empty";
    private static final String OLD_PASSWORD_MISMATCH_TEMPLATE = "Old password does not match for %s: %s";
    private static final String PASSWORD_CHANGE_FAILED_LOG_TEMPLATE = "Password change failed for {}: {} (old password mismatch)";
    private static final String STATUS_ALREADY_SET_TEMPLATE = "%s %s is already %s";
    private static final String STATUS_ALREADY_SET_LOG_TEMPLATE = "{} {} is already in state {}";
    private static final String ACTIVE_STATE = "active";
    private static final String INACTIVE_STATE = "inactive";
    private static final int MINIMUM_TRAINING_DURATION = 0;

    private ValidationUtils() {
    }

    public static void validateTrainerForCreate(Trainer trainer) {
        if (trainer == null) {
            throw new ValidationException(TRAINER_PROFILE_REQUIRED);
        }
        User trainerUser = trainer.getUser();
        TrainingType specialization = trainer.getSpecialization();

        if (isBlank(trainerUser.getFirstName())) {
            throw new ValidationException(TRAINER_FIRST_NAME_REQUIRED);
        }

        if (isBlank(trainerUser.getLastName())) {
            throw new ValidationException(TRAINER_LAST_NAME_REQUIRED);
        }

        if (specialization == null ||
                (specialization.getId() == null && isBlank(specialization.getTrainingTypeName()))) {
            throw new ValidationException(TRAINER_SPECIALIZATION_REQUIRED);
        }
    }

    public static void validateTrainerForUpdate(Trainer trainer) {
        validateTrainerForCreate(trainer);

        if (trainer.getId() == null && isBlank(trainer.getUser().getUsername())) {
            throw new ValidationException(TRAINER_ID_OR_USERNAME_REQUIRED);
        }
    }

    public static void validateTraineeForCreate(Trainee trainee) {
        if (trainee == null) {
            throw new ValidationException(TRAINEE_PROFILE_REQUIRED);
        }
        User traineeUser = trainee.getUser();

        if (isBlank(traineeUser.getFirstName())) {
            throw new ValidationException(TRAINEE_FIRST_NAME_REQUIRED);
        }

        if (isBlank(traineeUser.getLastName())) {
            throw new ValidationException(TRAINEE_LAST_NAME_REQUIRED);
        }
    }

    public static void validateTraineeForUpdate(Trainee trainee) {
        validateTraineeForCreate(trainee);

        if (trainee.getId() == null && isBlank(trainee.getUser().getUsername())) {
            throw new ValidationException(TRAINEE_ID_OR_USERNAME_REQUIRED);
        }
    }

    public static void validateTraining(Training training) {
        if (training == null) {
            throw new ValidationException(TRAINING_REQUIRED);
        }

        if (isBlank(training.getName())) {
            throw new ValidationException(TRAINING_NAME_REQUIRED);
        }

        if (training.getDate() == null) {
            throw new ValidationException(TRAINING_DATE_REQUIRED);
        }

        if (training.getDuration() <= MINIMUM_TRAINING_DURATION) {
            throw new ValidationException(TRAINING_DURATION_MUST_BE_POSITIVE);
        }

        if (training.getTrainee() == null && training.getTraineeId() == null) {
            throw new ValidationException(TRAINEE_REQUIRED_FOR_TRAINING);
        }

        if (training.getTrainer() == null && training.getTrainerId() == null) {
            throw new ValidationException(TRAINER_REQUIRED_FOR_TRAINING);
        }
    }

    public static void validatePassword(String password) {
        if (isBlank(password)) {
            throw new ValidationException(PASSWORD_REQUIRED);
        }
    }

    public static void validateOldPassword(String username, String profileType, String oldPassword, String currentPassword) {
        if (!Objects.equals(oldPassword, currentPassword)) {
            LOG.warn(PASSWORD_CHANGE_FAILED_LOG_TEMPLATE, profileType, username);

            throw new AuthenticationException(OLD_PASSWORD_MISMATCH_TEMPLATE.formatted(profileType, username));
        }
    }

    public static void validateActiveStatusChange(String username, String profileType, boolean currentStatus, boolean requestedStatus) {
        if (currentStatus == requestedStatus) {
            String state = requestedStatus ? ACTIVE_STATE : INACTIVE_STATE;
            LOG.warn(STATUS_ALREADY_SET_LOG_TEMPLATE, profileType, username, state);

            throw new IllegalStateException(STATUS_ALREADY_SET_TEMPLATE.formatted(profileType, username, state));
        }
    }

    private static boolean isBlank(String str) {
        return str == null || str.trim().isEmpty();
    }
}
