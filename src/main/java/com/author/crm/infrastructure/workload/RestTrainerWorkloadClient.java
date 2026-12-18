package com.author.crm.infrastructure.workload;

import com.author.crm.application.security.JwtTokenProvider;
import com.author.crm.application.workload.TrainerWorkloadClient;
import com.author.crm.application.workload.TrainerWorkloadEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cloud.client.circuitbreaker.CircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Component
public class RestTrainerWorkloadClient implements TrainerWorkloadClient {
    public static final String CIRCUIT_BREAKER_ID = "trainerWorkload";
    private static final Logger LOG = LoggerFactory.getLogger(RestTrainerWorkloadClient.class);
    private static final String BEARER_PREFIX = "Bearer ";
    private static final String TRANSACTION_ID_KEY = "transactionId";
    private static final String TRANSACTION_HEADER = "X-Transaction-Id";
    private static final String EVENT_MUST_NOT_BE_NULL_MESSAGE = "event must not be null";

    private final RestClient restClient;
    private final CircuitBreakerFactory<?, ?> circuitBreakerFactory;
    private final JwtTokenProvider jwtTokenProvider;
    private final WorkloadClientProperties properties;

    public RestTrainerWorkloadClient(
            @Qualifier("trainerWorkloadRestClient") RestClient restClient,
            CircuitBreakerFactory<?, ?> circuitBreakerFactory,
            JwtTokenProvider jwtTokenProvider,
            WorkloadClientProperties properties) {
        this.restClient = restClient;
        this.circuitBreakerFactory = circuitBreakerFactory;
        this.jwtTokenProvider = jwtTokenProvider;
        this.properties = properties;
    }

    @Override
    public void updateWorkload(TrainerWorkloadEvent event) {
        Objects.requireNonNull(event, EVENT_MUST_NOT_BE_NULL_MESSAGE);

        String transactionId = resolveTransactionId();
        WorkloadRequest payload = WorkloadRequest.from(event);
        String serviceToken = jwtTokenProvider.generateToken(
                properties.getServiceTokenSubject(),
                List.of(properties.getServiceTokenRole()));

        CircuitBreaker circuitBreaker = circuitBreakerFactory.create(CIRCUIT_BREAKER_ID);
        circuitBreaker.run(
                () -> sendWorkloadRequest(payload, serviceToken, transactionId),
                throwable -> handleFallback(event, transactionId, throwable)
        );
    }

    private Void sendWorkloadRequest(WorkloadRequest payload, String serviceToken, String transactionId) {
        try (MDC.MDCCloseable ignored = MDC.putCloseable(TRANSACTION_ID_KEY, transactionId)) {
            LOG.info("Sending workload update to service={} endpoint={} action={} trainer={} date={} duration={}",
                    properties.getServiceName(), properties.getEndpoint(), payload.actionType(),
                    payload.trainerUsername(), payload.trainingDate(), payload.trainingDuration());

            restClient.post()
                    .uri(properties.getEndpoint())
                    .contentType(MediaType.APPLICATION_JSON)
                    .header(HttpHeaders.AUTHORIZATION, BEARER_PREFIX + serviceToken)
                    .header(TRANSACTION_HEADER, transactionId)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();

            LOG.info("Workload update acknowledged by service={} action={} trainer={}",
                    properties.getServiceName(), payload.actionType(), payload.trainerUsername());

            return null;
        }
    }

    private Void handleFallback(TrainerWorkloadEvent event, String transactionId, Throwable throwable) {
        try (MDC.MDCCloseable ignored = MDC.putCloseable(TRANSACTION_ID_KEY, transactionId)) {
            LOG.error("Circuit breaker fallback for workload update: service={} action={} trainer={} date={} duration={} reason={}",
                    properties.getServiceName(), event.actionType(), event.trainerUsername(),
                    event.trainingDate(), event.trainingDuration(), throwable.getMessage(), throwable);

            return null;
        }
    }

    private static String resolveTransactionId() {
        String existing = MDC.get(TRANSACTION_ID_KEY);

        if (existing != null && !existing.isBlank()) {
            return existing.trim();
        }

        return UUID.randomUUID().toString();
    }
}
