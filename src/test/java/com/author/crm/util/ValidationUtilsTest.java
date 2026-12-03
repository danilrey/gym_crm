package com.author.crm.util;

import com.author.crm.exception.ValidationException;
import com.author.crm.model.Trainee;
import com.author.crm.model.Trainer;
import com.author.crm.model.Training;
import com.author.crm.model.TrainingType;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ValidationUtilsTest {
    private static final String TRAINER_FIRST_NAME = "John";
    private static final String LAST_NAME = "Doe";
    private static final String YOGA_TYPE = "Yoga";
    private static final String EMPTY_VALUE = "";
    private static final String BLANK_LAST_NAME = "  ";
    private static final String TRAINER_USERNAME = "John.Doe";
    private static final String TRAINEE_FIRST_NAME = "Jane";
    private static final String ADDRESS = "Address";
    private static final String BLANK_VALUE = "   ";
    private static final String TRAINEE_USERNAME = "Jane.Doe";
    private static final String CARDIO_NAME = "Cardio";
    private static final String VALID_PASSWORD = "validPassword123";
    private static final LocalDate VALID_DATE = LocalDate.of(2026, 5, 1);
    private static final long PROFILE_ID = 1L;
    private static final long TRAINING_ID = 1L;
    private static final int ZERO_DURATION = 0;
    private static final long TRAINER_ID = 2L;
    private static final int VALID_DURATION = 60;

    @Test
    void validateTrainerForCreateSuccessAndFailures() {
        Trainer valid = new Trainer(null, TRAINER_FIRST_NAME, LAST_NAME, null, null, true, new TrainingType(YOGA_TYPE));

        assertDoesNotThrow(() -> ValidationUtils.validateTrainerForCreate(valid));

        assertThrows(ValidationException.class, () -> ValidationUtils.validateTrainerForCreate(null));
        assertThrows(ValidationException.class, () -> ValidationUtils.validateTrainerForCreate(
                new Trainer(null, EMPTY_VALUE, LAST_NAME, null, null, true, new TrainingType(YOGA_TYPE))));
        assertThrows(ValidationException.class, () -> ValidationUtils.validateTrainerForCreate(
                new Trainer(null, TRAINER_FIRST_NAME, BLANK_LAST_NAME, null, null, true, new TrainingType(YOGA_TYPE))));
        assertThrows(ValidationException.class, () -> ValidationUtils.validateTrainerForCreate(
                new Trainer(null, TRAINER_FIRST_NAME, LAST_NAME, null, null, true, null)));
    }

    @Test
    void validateTrainerForUpdateRequiresIdOrUsername() {
        Trainer validWithId = new Trainer(PROFILE_ID, TRAINER_FIRST_NAME, LAST_NAME, null, null, true, new TrainingType(YOGA_TYPE));
        Trainer validWithUsername = new Trainer(null, TRAINER_FIRST_NAME, LAST_NAME, TRAINER_USERNAME, null, true, new TrainingType(YOGA_TYPE));
        Trainer invalid = new Trainer(null, TRAINER_FIRST_NAME, LAST_NAME, null, null, true, new TrainingType(YOGA_TYPE));

        assertDoesNotThrow(() -> ValidationUtils.validateTrainerForUpdate(validWithId));
        assertDoesNotThrow(() -> ValidationUtils.validateTrainerForUpdate(validWithUsername));

        assertThrows(ValidationException.class, () -> ValidationUtils.validateTrainerForUpdate(invalid));
    }

    @Test
    void validateTraineeForCreateSuccessAndFailures() {
        Trainee valid = new Trainee(null, TRAINEE_FIRST_NAME, LAST_NAME, null, null, true, VALID_DATE, ADDRESS);

        assertDoesNotThrow(() -> ValidationUtils.validateTraineeForCreate(valid));

        assertThrows(ValidationException.class, () -> ValidationUtils.validateTraineeForCreate(null));
        assertThrows(ValidationException.class, () -> ValidationUtils.validateTraineeForCreate(
                new Trainee(null, EMPTY_VALUE, LAST_NAME, null, null, true, null, null)));
        assertThrows(ValidationException.class, () -> ValidationUtils.validateTraineeForCreate(
                new Trainee(null, TRAINEE_FIRST_NAME, BLANK_VALUE, null, null, true, null, null)));
    }

    @Test
    void validateTraineeForUpdateRequiresIdOrUsername() {
        Trainee validWithId = new Trainee(PROFILE_ID, TRAINEE_FIRST_NAME, LAST_NAME, null, null, true, null, null);
        Trainee validWithUsername = new Trainee(null, TRAINEE_FIRST_NAME, LAST_NAME, TRAINEE_USERNAME, null, true, null, null);
        Trainee invalid = new Trainee(null, TRAINEE_FIRST_NAME, LAST_NAME, null, null, true, null, null);

        assertDoesNotThrow(() -> ValidationUtils.validateTraineeForUpdate(validWithId));
        assertDoesNotThrow(() -> ValidationUtils.validateTraineeForUpdate(validWithUsername));

        assertThrows(ValidationException.class, () -> ValidationUtils.validateTraineeForUpdate(invalid));
    }

    @Test
    void validateTrainingSuccessAndFailures() {
        Training valid = new Training(TRAINING_ID, PROFILE_ID, TRAINER_ID, CARDIO_NAME, new TrainingType(CARDIO_NAME), VALID_DATE, VALID_DURATION);

        assertDoesNotThrow(() -> ValidationUtils.validateTraining(valid));

        assertThrows(ValidationException.class, () -> ValidationUtils.validateTraining(null));
        assertThrows(ValidationException.class, () -> ValidationUtils.validateTraining(
                new Training(TRAINING_ID, PROFILE_ID, TRAINER_ID, EMPTY_VALUE, new TrainingType(CARDIO_NAME), VALID_DATE, VALID_DURATION)));
        assertThrows(ValidationException.class, () -> ValidationUtils.validateTraining(
                new Training(TRAINING_ID, PROFILE_ID, TRAINER_ID, CARDIO_NAME, new TrainingType(CARDIO_NAME), null, VALID_DURATION)));
        assertThrows(ValidationException.class, () -> ValidationUtils.validateTraining(
                new Training(TRAINING_ID, PROFILE_ID, TRAINER_ID, CARDIO_NAME, new TrainingType(CARDIO_NAME), VALID_DATE, ZERO_DURATION)));
        assertThrows(ValidationException.class, () -> ValidationUtils.validateTraining(
                new Training(TRAINING_ID, null, TRAINER_ID, CARDIO_NAME, new TrainingType(CARDIO_NAME), VALID_DATE, VALID_DURATION)));
        assertThrows(ValidationException.class, () -> ValidationUtils.validateTraining(
                new Training(TRAINING_ID, PROFILE_ID, null, CARDIO_NAME, new TrainingType(CARDIO_NAME), VALID_DATE, VALID_DURATION)));
    }

    @Test
    void validatePasswordRejectsBlank() {
        assertDoesNotThrow(() -> ValidationUtils.validatePassword(VALID_PASSWORD));
        assertThrows(ValidationException.class, () -> ValidationUtils.validatePassword(null));
        assertThrows(ValidationException.class, () -> ValidationUtils.validatePassword(EMPTY_VALUE));
        assertThrows(ValidationException.class, () -> ValidationUtils.validatePassword(BLANK_VALUE));
    }
}
