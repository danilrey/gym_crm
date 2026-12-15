package com.author.crm.util;

import com.author.crm.domain.exception.ValidationException;
import com.author.crm.domain.model.Trainee;
import com.author.crm.domain.model.Trainer;
import com.author.crm.domain.model.Training;
import com.author.crm.domain.model.TrainingType;
import com.author.crm.domain.validation.ValidationUtils;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ValidationUtilsTest {
    private static final String TRAINER_FIRST_NAME = "John";
    private static final String LAST_NAME = "Doe";
    private static final TrainingType YOGA_TYPE = TrainingType.YOGA;
    private static final String EMPTY_VALUE = "";
    private static final String BLANK_LAST_NAME = "  ";
    private static final String TRAINER_USERNAME = "John.Doe";
    private static final String TRAINEE_FIRST_NAME = "Jane";
    private static final String ADDRESS = "Address";
    private static final String BLANK_VALUE = "   ";
    private static final String TRAINEE_USERNAME = "Jane.Doe";
    private static final String CARDIO_NAME = "Cardio";
    private static final TrainingType FITNESS_TYPE = TrainingType.FITNESS;
    private static final String VALID_PASSWORD = "validPassword123";
    private static final LocalDate VALID_DATE = LocalDate.of(2026, 5, 1);
    private static final LocalDate PERIOD_FROM = LocalDate.of(2026, 5, 1);
    private static final LocalDate PERIOD_TO = LocalDate.of(2026, 5, 2);
    private static final long PROFILE_ID = 1L;
    private static final long TRAINING_ID = 1L;
    private static final int ZERO_DURATION = 0;
    private static final long TRAINER_ID = 2L;
    private static final int VALID_DURATION = 60;

    @Test
    void validateTrainerForCreateSuccessAndFailures() {
        Trainer valid = new Trainer(null, TRAINER_FIRST_NAME, LAST_NAME, null, null, true, YOGA_TYPE);

        assertDoesNotThrow(() -> ValidationUtils.validateTrainerForCreate(valid));

        assertThrows(ValidationException.class, () -> ValidationUtils.validateTrainerForCreate(null));
        assertThrows(ValidationException.class, () -> ValidationUtils.validateTrainerForCreate(
                new Trainer(null, EMPTY_VALUE, LAST_NAME, null, null, true, YOGA_TYPE)));
        assertThrows(ValidationException.class, () -> ValidationUtils.validateTrainerForCreate(
                new Trainer(null, TRAINER_FIRST_NAME, BLANK_LAST_NAME, null, null, true, YOGA_TYPE)));
        assertThrows(ValidationException.class, () -> ValidationUtils.validateTrainerForCreate(
                new Trainer(null, TRAINER_FIRST_NAME, LAST_NAME, null, null, true, null)));
    }

    @Test
    void validateTrainerForUpdateRequiresIdOrUsername() {
        Trainer validWithId = new Trainer(PROFILE_ID, TRAINER_FIRST_NAME, LAST_NAME, null, null, true, YOGA_TYPE);
        Trainer validWithUsername = new Trainer(null, TRAINER_FIRST_NAME, LAST_NAME, TRAINER_USERNAME, null, true, YOGA_TYPE);
        Trainer validReadOnlySpecialization = new Trainer(null, TRAINER_FIRST_NAME, LAST_NAME, TRAINER_USERNAME, null, true, null);
        Trainer invalid = new Trainer(null, TRAINER_FIRST_NAME, LAST_NAME, null, null, true, YOGA_TYPE);

        assertDoesNotThrow(() -> ValidationUtils.validateTrainerForUpdate(validWithId));
        assertDoesNotThrow(() -> ValidationUtils.validateTrainerForUpdate(validWithUsername));
        assertDoesNotThrow(() -> ValidationUtils.validateTrainerForUpdate(validReadOnlySpecialization));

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
        Trainee validTrainee = new Trainee(PROFILE_ID, TRAINEE_FIRST_NAME, LAST_NAME, TRAINEE_USERNAME, null, true, null, null);
        Trainer validTrainer = new Trainer(TRAINER_ID, TRAINER_FIRST_NAME, LAST_NAME, TRAINER_USERNAME, null, true, YOGA_TYPE);
        Training valid = new Training(TRAINING_ID, validTrainee, validTrainer, CARDIO_NAME, FITNESS_TYPE, VALID_DATE, VALID_DURATION);

        assertDoesNotThrow(() -> ValidationUtils.validateTraining(valid));

        assertThrows(ValidationException.class, () -> ValidationUtils.validateTraining(null));
        assertThrows(ValidationException.class, () -> ValidationUtils.validateTraining(
                new Training(TRAINING_ID, validTrainee, validTrainer, EMPTY_VALUE, FITNESS_TYPE, VALID_DATE, VALID_DURATION)));
        assertThrows(ValidationException.class, () -> ValidationUtils.validateTraining(
                new Training(TRAINING_ID, validTrainee, validTrainer, CARDIO_NAME, FITNESS_TYPE, null, VALID_DURATION)));
        assertThrows(ValidationException.class, () -> ValidationUtils.validateTraining(
                new Training(TRAINING_ID, validTrainee, validTrainer, CARDIO_NAME, FITNESS_TYPE, VALID_DATE, ZERO_DURATION)));
        assertThrows(ValidationException.class, () -> ValidationUtils.validateTraining(
                new Training(TRAINING_ID, null, validTrainer, CARDIO_NAME, FITNESS_TYPE, VALID_DATE, VALID_DURATION)));
        assertThrows(ValidationException.class, () -> ValidationUtils.validateTraining(
                new Training(TRAINING_ID, validTrainee, null, CARDIO_NAME, FITNESS_TYPE, VALID_DATE, VALID_DURATION)));
    }

    @Test
    void validatePasswordRejectsBlank() {
        assertDoesNotThrow(() -> ValidationUtils.validatePassword(VALID_PASSWORD));
        assertThrows(ValidationException.class, () -> ValidationUtils.validatePassword(null));
        assertThrows(ValidationException.class, () -> ValidationUtils.validatePassword(EMPTY_VALUE));
        assertThrows(ValidationException.class, () -> ValidationUtils.validatePassword(BLANK_VALUE));
    }

    @Test
    void validateTrainingPeriodAllowsMissingOrOrderedDatesAndRejectsReversedDates() {
        assertDoesNotThrow(() -> ValidationUtils.validateTrainingPeriod(null, PERIOD_TO));
        assertDoesNotThrow(() -> ValidationUtils.validateTrainingPeriod(PERIOD_FROM, null));
        assertDoesNotThrow(() -> ValidationUtils.validateTrainingPeriod(PERIOD_FROM, PERIOD_FROM));
        assertDoesNotThrow(() -> ValidationUtils.validateTrainingPeriod(PERIOD_FROM, PERIOD_TO));
        assertThrows(ValidationException.class, () -> ValidationUtils.validateTrainingPeriod(PERIOD_TO, PERIOD_FROM));
    }
}
