package com.author.crm.infrastructure.monitoring.metrics;

import com.author.crm.domain.exception.AccessDeniedException;
import com.author.crm.domain.exception.AccountLockedException;
import com.author.crm.domain.exception.AuthenticationException;
import com.author.crm.domain.model.Training;
import com.author.crm.domain.model.TrainingType;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CrmMetricsAspectTest {
    private static final String OPERATION_NAME = "selectTraineeProfile";
    private static final String RESULT_VALUE = "ok";
    private static final String INVALID_CREDENTIALS_MESSAGE = "Invalid credentials";
    private static final String ACCOUNT_LOCKED_MESSAGE = "Account locked";
    private static final String ACCESS_DENIED_MESSAGE = "Forbidden";
    private static final String UNEXPECTED_FAILURE_MESSAGE = "Failure";
    private static final String NON_TRAINING_OBJECT = "not-a-training";
    private static final int EXPECTED_FAILURE_COUNT = 2;

    @Mock
    private CrmMetricsRecorder metricsRecorder;
    @Mock
    private ProceedingJoinPoint joinPoint;
    @Mock
    private Signature signature;

    private CrmMetricsAspect aspect;

    @BeforeEach
    void setUp() {
        aspect = new CrmMetricsAspect(metricsRecorder);
    }

    @Test
    void timesSuccessfulFacadeOperation() throws Throwable {
        when(joinPoint.getSignature()).thenReturn(signature);
        when(signature.getName()).thenReturn(OPERATION_NAME);
        when(joinPoint.proceed()).thenReturn(RESULT_VALUE);

        Object result = aspect.timeFacadeOperation(joinPoint);

        assertEquals(RESULT_VALUE, result);
        verify(metricsRecorder).recordFacadeOperationDuration(eq(OPERATION_NAME), eq(true), anyLong());
    }

    @Test
    void timesFailedFacadeOperationAndRethrowsException() throws Throwable {
        when(joinPoint.getSignature()).thenReturn(signature);
        when(signature.getName()).thenReturn(OPERATION_NAME);
        when(joinPoint.proceed()).thenThrow(new IllegalStateException(UNEXPECTED_FAILURE_MESSAGE));

        assertThrows(IllegalStateException.class, () -> aspect.timeFacadeOperation(joinPoint));
        verify(metricsRecorder).recordFacadeOperationDuration(eq(OPERATION_NAME), eq(false), anyLong());
    }

    @Test
    void countsRegistrationsAndTrainingCreation() {
        Training training = new Training();
        training.setType(TrainingType.FITNESS);

        aspect.countTraineeRegistration();
        aspect.countTrainerRegistration();
        aspect.countTrainingCreated(training);
        aspect.countTrainingCreated(NON_TRAINING_OBJECT);

        verify(metricsRecorder).recordTraineeRegistration();
        verify(metricsRecorder).recordTrainerRegistration();
        verify(metricsRecorder).recordTrainingCreated(TrainingType.FITNESS);
    }

    @Test
    void countsAuthenticationAttemptSuccessAndFailures() throws Throwable {
        when(joinPoint.proceed())
                .thenReturn(RESULT_VALUE)
                .thenThrow(new AuthenticationException(INVALID_CREDENTIALS_MESSAGE))
                .thenThrow(new AccountLockedException(ACCOUNT_LOCKED_MESSAGE));

        Object result = aspect.countAuthenticationAttempt(joinPoint);
        assertEquals(RESULT_VALUE, result);
        verify(metricsRecorder).recordAuthenticationAttempt(true);

        assertThrows(AuthenticationException.class, () -> aspect.countAuthenticationAttempt(joinPoint));
        assertThrows(AccountLockedException.class, () -> aspect.countAuthenticationAttempt(joinPoint));

        verify(metricsRecorder, times(EXPECTED_FAILURE_COUNT)).recordAuthenticationAttempt(false);
    }

    @Test
    void doesNotRecordAuthFailureOnAccessDeniedException() throws Throwable {
        when(joinPoint.proceed()).thenThrow(new AccessDeniedException(ACCESS_DENIED_MESSAGE));

        assertThrows(AccessDeniedException.class, () -> aspect.countAuthenticationAttempt(joinPoint));
        verifyNoInteractions(metricsRecorder);
    }
}
