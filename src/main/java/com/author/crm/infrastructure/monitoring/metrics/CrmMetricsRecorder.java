package com.author.crm.infrastructure.monitoring.metrics;

import com.author.crm.domain.model.TrainingType;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
public class CrmMetricsRecorder {
    private static final Logger LOG = LoggerFactory.getLogger(CrmMetricsRecorder.class);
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
    private static final String TRAINEE_REGISTRATIONS_DESC = "Total number of registered trainee profiles";
    private static final String TRAINER_REGISTRATIONS_DESC = "Total number of registered trainer profiles";
    private static final String TRAININGS_CREATED_DESC = "Total number of created training sessions";
    private static final String AUTH_ATTEMPTS_DESC = "Total number of authentication attempts by outcome";
    private static final String FACADE_OPERATION_DURATION_DESC = "Execution time of Gym CRM facade operations";


    private final MeterRegistry meterRegistry;
    private final Counter traineeRegistrationsCounter;
    private final Counter trainerRegistrationsCounter;
    private final Counter authSuccessCounter;
    private final Counter authFailureCounter;

    public CrmMetricsRecorder(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
        this.traineeRegistrationsCounter = Counter.builder(TRAINEE_REGISTRATIONS)
                .description(TRAINEE_REGISTRATIONS_DESC)
                .register(meterRegistry);
        this.trainerRegistrationsCounter = Counter.builder(TRAINER_REGISTRATIONS)
                .description(TRAINER_REGISTRATIONS_DESC)
                .register(meterRegistry);
        this.authSuccessCounter = buildAuthCounter(OUTCOME_SUCCESS);
        this.authFailureCounter = buildAuthCounter(OUTCOME_FAILURE);
    }

    public void recordTraineeRegistration() {
        traineeRegistrationsCounter.increment();
        logRegistration(TRAINEE_REGISTRATIONS);
    }

    public void recordTrainerRegistration() {
        trainerRegistrationsCounter.increment();
        logRegistration(TRAINER_REGISTRATIONS);
    }

    public void recordTrainingCreated(TrainingType trainingType) {
        String typeTag = trainingType != null ? trainingType.getDisplayName() : UNKNOWN_TRAINING_TYPE;

        Counter.builder(TRAININGS_CREATED)
                .description(TRAININGS_CREATED_DESC)
                .tag(TAG_TRAINING_TYPE, typeTag)
                .register(meterRegistry)
                .increment();
        LOG.debug("Incremented metric {} for training_type={}", TRAININGS_CREATED, typeTag);
    }

    public void recordAuthenticationAttempt(boolean success) {
        if (success) {
            authSuccessCounter.increment();
        } else {
            authFailureCounter.increment();
        }
        LOG.debug("Incremented metric {} with outcome={}", AUTH_ATTEMPTS, outcomeTag(success));
    }

    public void recordFacadeOperationDuration(String operation, boolean success, long durationNanos) {
        String outcome = outcomeTag(success);

        Timer.builder(FACADE_OPERATION_DURATION)
                .description(FACADE_OPERATION_DURATION_DESC)
                .tag(TAG_OPERATION, operation)
                .tag(TAG_OUTCOME, outcome)
                .register(meterRegistry)
                .record(durationNanos, TimeUnit.NANOSECONDS);
        LOG.debug("Recorded metric {} for operation={} outcome={} durationNanos={}",
                FACADE_OPERATION_DURATION, operation, outcome, durationNanos);
    }

    private Counter buildAuthCounter(String outcome) {
        return Counter.builder(AUTH_ATTEMPTS)
                .description(AUTH_ATTEMPTS_DESC)
                .tag(TAG_OUTCOME, outcome)
                .register(meterRegistry);
    }

    private void logRegistration(String metricName) {
        LOG.debug("Incremented metric {}", metricName);
    }

    private static String outcomeTag(boolean success) {
        return success ? OUTCOME_SUCCESS : OUTCOME_FAILURE;
    }
}
