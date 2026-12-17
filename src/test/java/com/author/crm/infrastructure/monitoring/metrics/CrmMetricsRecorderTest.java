package com.author.crm.infrastructure.monitoring.metrics;

import com.author.crm.domain.model.TrainingType;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CrmMetricsRecorderTest {
    private static final String TRAINEE_REGISTRATIONS = "gym.crm.trainee.registrations";
    private static final String TRAINER_REGISTRATIONS = "gym.crm.trainer.registrations";
    private static final String TRAININGS_CREATED = "gym.crm.training.creations";
    private static final String AUTH_ATTEMPTS = "gym.crm.auth.attempts";
    private static final String FACADE_OPERATION_DURATION = "gym.crm.facade.operation.duration";
    private static final String TAG_TRAINING_TYPE = "training_type";
    private static final String TAG_OUTCOME = "outcome";
    private static final String TAG_OPERATION = "operation";
    private static final String OUTCOME_SUCCESS = "success";
    private static final String OUTCOME_FAILURE = "failure";
    private static final String UNKNOWN_TRAINING_TYPE = "unknown";
    private static final double ZERO = 0.0;
    private static final double ONE = 1.0;
    private static final double TWO = 2.0;
    private static final long ONE_COUNT = 1L;
    private static final long SAMPLE_DURATION_NANOS = 2_500_000L;
    private static final String OPERATION_CREATE_TRAINEE = "createTrainee";
    private static final String OPERATION_LOGIN = "login";

    private SimpleMeterRegistry meterRegistry;
    private CrmMetricsRecorder recorder;

    @BeforeEach
    void setUp() {
        meterRegistry = new SimpleMeterRegistry();
        recorder = new CrmMetricsRecorder(meterRegistry);
    }

    @Test
    void initializesBaseCountersAtZero() {
        assertEquals(ZERO, meterRegistry.get(TRAINEE_REGISTRATIONS).counter().count());
        assertEquals(ZERO, meterRegistry.get(TRAINER_REGISTRATIONS).counter().count());
        assertEquals(ZERO, meterRegistry.get(AUTH_ATTEMPTS)
                .tag(TAG_OUTCOME, OUTCOME_SUCCESS).counter().count());
        assertEquals(ZERO, meterRegistry.get(AUTH_ATTEMPTS)
                .tag(TAG_OUTCOME, OUTCOME_FAILURE).counter().count());
    }

    @Test
    void recordsTraineeAndTrainerRegistrations() {
        recorder.recordTraineeRegistration();
        recorder.recordTraineeRegistration();
        recorder.recordTrainerRegistration();

        assertEquals(TWO, meterRegistry.get(TRAINEE_REGISTRATIONS).counter().count());
        assertEquals(ONE, meterRegistry.get(TRAINER_REGISTRATIONS).counter().count());
    }

    @Test
    void recordsTrainingsCreatedByTrainingTypeAndUnknown() {
        recorder.recordTrainingCreated(TrainingType.YOGA);
        recorder.recordTrainingCreated(null);

        Counter yogaCounter = meterRegistry.get(TRAININGS_CREATED)
                .tag(TAG_TRAINING_TYPE, TrainingType.YOGA.getDisplayName())
                .counter();
        Counter unknownCounter = meterRegistry.get(TRAININGS_CREATED)
                .tag(TAG_TRAINING_TYPE, UNKNOWN_TRAINING_TYPE)
                .counter();

        assertEquals(ONE, yogaCounter.count());
        assertEquals(ONE, unknownCounter.count());
    }

    @Test
    void recordsAuthenticationAttemptsByOutcome() {
        recorder.recordAuthenticationAttempt(true);
        recorder.recordAuthenticationAttempt(false);
        recorder.recordAuthenticationAttempt(false);

        assertEquals(ONE, meterRegistry.get(AUTH_ATTEMPTS)
                .tag(TAG_OUTCOME, OUTCOME_SUCCESS).counter().count());
        assertEquals(TWO, meterRegistry.get(AUTH_ATTEMPTS)
                .tag(TAG_OUTCOME, OUTCOME_FAILURE).counter().count());
    }

    @Test
    void recordsFacadeOperationDurationByOperationAndOutcome() {
        recorder.recordFacadeOperationDuration(OPERATION_CREATE_TRAINEE, true, SAMPLE_DURATION_NANOS);
        recorder.recordFacadeOperationDuration(OPERATION_LOGIN, false, SAMPLE_DURATION_NANOS);

        Timer successTimer = meterRegistry.get(FACADE_OPERATION_DURATION)
                .tag(TAG_OPERATION, OPERATION_CREATE_TRAINEE)
                .tag(TAG_OUTCOME, OUTCOME_SUCCESS)
                .timer();
        Timer failureTimer = meterRegistry.get(FACADE_OPERATION_DURATION)
                .tag(TAG_OPERATION, OPERATION_LOGIN)
                .tag(TAG_OUTCOME, OUTCOME_FAILURE)
                .timer();

        assertNotNull(successTimer);
        assertEquals(ONE_COUNT, successTimer.count());
        assertTrue(successTimer.totalTime(TimeUnit.NANOSECONDS) > ZERO);
        assertEquals(ONE_COUNT, failureTimer.count());
    }
}
