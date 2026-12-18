package com.author.crm.infrastructure.monitoring.metrics;

import com.author.crm.domain.exception.AccountLockedException;
import com.author.crm.domain.exception.AuthenticationException;
import com.author.crm.domain.model.Training;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class CrmMetricsAspect {
    private static final String TRAINING_RESULT_PARAM = "result";

    private final CrmMetricsRecorder metricsRecorder;

    public CrmMetricsAspect(CrmMetricsRecorder metricsRecorder) {
        this.metricsRecorder = metricsRecorder;
    }

    @Pointcut("execution(public * com.author.crm.application.facade.Facade.*(..))")
    public void facadeOperations() {
    }

    @Pointcut("execution(* com.author.crm.application.facade.Facade.createTrainee(..))")
    public void traineeCreation() {
    }

    @Pointcut("execution(* com.author.crm.application.facade.Facade.createTrainer(..))")
    public void trainerCreation() {
    }

    @Pointcut("execution(* com.author.crm.application.facade.Facade.addTraining(..))")
    public void trainingCreation() {
    }

    @Pointcut("execution(* com.author.crm.application.security.AuthenticationService.authenticate(..))")
    public void authenticationAttempt() {
    }

    @Around("facadeOperations()")
    public Object timeFacadeOperation(ProceedingJoinPoint joinPoint) throws Throwable {
        String operation = joinPoint.getSignature().getName();
        long startNanos = System.nanoTime();
        boolean success = false;

        try {
            Object result = joinPoint.proceed();
            success = true;

            return result;
        } finally {
            metricsRecorder.recordFacadeOperationDuration(operation, success, System.nanoTime() - startNanos);
        }
    }

    @AfterReturning("traineeCreation()")
    public void countTraineeRegistration() {
        metricsRecorder.recordTraineeRegistration();
    }

    @AfterReturning("trainerCreation()")
    public void countTrainerRegistration() {
        metricsRecorder.recordTrainerRegistration();
    }

    @AfterReturning(pointcut = "trainingCreation()", returning = TRAINING_RESULT_PARAM, argNames = TRAINING_RESULT_PARAM)
    public void countTrainingCreated(Object result) {
        if (result instanceof Training training) {
            metricsRecorder.recordTrainingCreated(training.getType());
        }
    }

    @Around("authenticationAttempt()")
    public Object countAuthenticationAttempt(ProceedingJoinPoint joinPoint) throws Throwable {
        try {
            Object result = joinPoint.proceed();
            metricsRecorder.recordAuthenticationAttempt(true);

            return result;
        } catch (AuthenticationException | AccountLockedException exception) {
            metricsRecorder.recordAuthenticationAttempt(false);

            throw exception;
        }
    }
}
