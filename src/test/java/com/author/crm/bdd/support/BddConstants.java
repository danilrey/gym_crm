package com.author.crm.bdd.support;

import java.time.Duration;

public final class BddConstants {
    public static final String API_TRAINEES = "/api/trainees";
    public static final String API_TRAINEES_STATUS = "/api/trainees/status";
    public static final String API_TRAINERS = "/api/trainers";
    public static final String API_TRAININGS = "/api/trainings";
    public static final String API_TRAINING_BY_ID = "/api/trainings/{id}";
    public static final String API_AUTH_LOGIN = "/api/auth/login";
    public static final String API_AUTH_LOGOUT = "/api/auth/logout";
    public static final String API_WORKLOAD_BY_USERNAME = "/api/workloads/{username}";
    public static final String API_WORKLOAD_MONTHLY = "/api/workloads/{username}/years/{year}/months/{month}";
    public static final String PARAM_USERNAME = "username";
    public static final String FIELD_USERNAME = "username";
    public static final String FIELD_PASSWORD = "password";
    public static final String FIELD_TOKEN = "token";
    public static final String FIELD_TOKEN_TYPE = "tokenType";
    public static final String FIELD_FIRST_NAME = "firstName";
    public static final String FIELD_LAST_NAME = "lastName";
    public static final String FIELD_DATE_OF_BIRTH = "dateOfBirth";
    public static final String FIELD_ADDRESS = "address";
    public static final String FIELD_SPECIALIZATION = "specialization";
    public static final String FIELD_IS_ACTIVE = "isActive";
    public static final String FIELD_TRAINEE_USERNAME = "traineeUsername";
    public static final String FIELD_TRAINER_USERNAME = "trainerUsername";
    public static final String FIELD_TRAINING_NAME = "trainingName";
    public static final String FIELD_TRAINING_DATE = "trainingDate";
    public static final String FIELD_TRAINING_DURATION = "trainingDuration";
    public static final String FIELD_ACTION_TYPE = "actionType";
    public static final String FIELD_TRAINING_SUMMARY_DURATION = "trainingSummaryDuration";
    public static final String MAIN_TOPIC = "trainer-workload-events";
    public static final String DLT_TOPIC = "trainer-workload-events.dlt";
    public static final int KAFKA_PARTITION_ZERO = 0;
    public static final String AUTO_OFFSET_RESET_LATEST = "latest";
    public static final String BEARER_PREFIX = "Bearer ";
    public static final String TOKEN_TYPE_BEARER = "Bearer";
    public static final String MDC_TRANSACTION_ID = "transactionId";
    public static final String SERVICE_SUBJECT = "gym-crm";
    public static final String ROLE_SERVICE = "ROLE_SERVICE";
    public static final String ACTION_DELETE = "DELETE";
    public static final String DEFAULT_TRAINEE_DOB = "1996-05-15";
    public static final String DEFAULT_TRAINEE_ADDRESS = "Main St 10";
    public static final String UPDATED_TRAINEE_DOB = "1995-04-10";
    public static final String INTEGRATION_TRAINEE_DOB = "1997-03-20";
    public static final String INTEGRATION_TRAINEE_ADDRESS = "Integration Ave 1";
    public static final String DEFAULT_TRAINING_DATE = "2026-09-01";
    public static final String UNAUTHORIZED_TRAINING_NAME = "Unauthorized Session";
    public static final String BLOCKED_TRAINING_NAME = "Blocked Training";
    public static final int DEFAULT_TRAINING_DURATION = 60;
    public static final Duration KAFKA_RECORD_TIMEOUT = Duration.ofSeconds(10);
    public static final Duration KAFKA_DRAIN_WAIT = Duration.ofSeconds(5);
    public static final Duration KAFKA_DRAIN_FLUSH = Duration.ofMillis(300);
    public static final Duration KAFKA_NEGATIVE_WAIT = Duration.ofSeconds(2);
    public static final Duration KAFKA_POLL_STEP = Duration.ofMillis(250);
    public static final Duration E2E_AWAIT_TIMEOUT = Duration.ofSeconds(15);
    public static final Duration E2E_POLL_INTERVAL = Duration.ofMillis(500);

    private BddConstants() {
    }
}
