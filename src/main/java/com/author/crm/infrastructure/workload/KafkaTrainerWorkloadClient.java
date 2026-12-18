package com.author.crm.infrastructure.workload;

import com.author.crm.application.security.JwtTokenProvider;
import com.author.crm.application.workload.TrainerWorkloadClient;
import com.author.crm.application.workload.TrainerWorkloadEvent;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.cloud.client.circuitbreaker.CircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Component
public class KafkaTrainerWorkloadClient implements TrainerWorkloadClient {
    private static final Logger LOG = LoggerFactory.getLogger(KafkaTrainerWorkloadClient.class);
    public static final String CIRCUIT_BREAKER_ID = "trainerWorkload";
    public static final String TRANSACTION_HEADER = "X-Transaction-Id";
    public static final String ERROR_HEADER = "X-Error-Message";
    private static final JsonMapper JSON_MAPPER = JsonMapper.shared();
    private static final String BEARER_PREFIX_TEMPLATE = "Bearer %s";
    private static final String TRANSACTION_ID_KEY = "transactionId";
    private static final String EVENT_MUST_NOT_BE_NULL_MESSAGE = "event must not be null";
    private static final String MISSING_REQUIRED_FIELD_TRAINER_USERNAME = "Missing required field: trainerUsername";
    private static final String MISSING_REQUIRED_FIELD_TRAINER_FIRST_NAME = "Missing required field: trainerFirstName";
    private static final String MISSING_REQUIRED_FIELD_TRAINER_LAST_NAME = "Missing required field: trainerLastName";
    private static final String INVALID_REQUIRED_FIELD_TRAINING_DURATION_MUST_BE_POSITIVE = "Invalid required field: trainingDuration must be positive";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final CircuitBreakerFactory<?, ?> circuitBreakerFactory;
    private final JwtTokenProvider jwtTokenProvider;
    private final WorkloadMessagingProperties properties;

    public KafkaTrainerWorkloadClient(
            KafkaTemplate<String, String> kafkaTemplate,
            CircuitBreakerFactory<?, ?> circuitBreakerFactory,
            JwtTokenProvider jwtTokenProvider,
            WorkloadMessagingProperties properties) {
        this.kafkaTemplate = kafkaTemplate;
        this.circuitBreakerFactory = circuitBreakerFactory;
        this.jwtTokenProvider = jwtTokenProvider;
        this.properties = properties;
    }

    @Override
    public void updateWorkload(TrainerWorkloadEvent event) {
        Objects.requireNonNull(event, EVENT_MUST_NOT_BE_NULL_MESSAGE);

        String transactionId = resolveTransactionId();
        WorkloadMessage message = WorkloadMessage.from(event);
        String payloadJson = JSON_MAPPER.writeValueAsString(message);
        String serviceToken = jwtTokenProvider.generateToken(
                properties.getServiceTokenSubject(),
                List.of(properties.getServiceTokenRole()));
        Optional<String> validationError = validateRequiredFields(event);
        String targetTopic = validationError.isPresent()
                ? properties.getKafka().getDltTopic()
                : properties.getKafka().getTopic();

        ProducerRecord<String, String> record = buildRecord(
                targetTopic, event.trainerUsername(), payloadJson, serviceToken, transactionId, validationError.orElse(null));

        validationError.ifPresent(s -> LOG.warn("Routing invalid workload message to DLT topic={} trainer={} reason={}",
                targetTopic, event.trainerUsername(), s));

        CircuitBreaker circuitBreaker = circuitBreakerFactory.create(CIRCUIT_BREAKER_ID);
        circuitBreaker.run(
                () -> publishAsync(record, event, transactionId),
                throwable -> handleFallback(targetTopic, event, transactionId, throwable)
        );
    }

    private Void publishAsync(ProducerRecord<String, String> record, TrainerWorkloadEvent event, String transactionId) {
        try (MDC.MDCCloseable ignored = MDC.putCloseable(TRANSACTION_ID_KEY, transactionId)) {
            LOG.info("Publishing workload message to topic={} key={} action={} date={} duration={}",
                    record.topic(), record.key(), event.actionType(), event.trainingDate(), event.trainingDuration());

            CompletableFuture<SendResult<String, String>> future = kafkaTemplate.send(record);

            future.whenComplete((result, error) -> logDeliveryOutcome(record.topic(), event, transactionId, result, error));

            return null;
        }
    }

    private void logDeliveryOutcome(String topic,
                                    TrainerWorkloadEvent event,
                                    String transactionId,
                                    SendResult<String, String> result,
                                    Throwable error) {
        try (MDC.MDCCloseable ignored = MDC.putCloseable(TRANSACTION_ID_KEY, transactionId)) {
            if (error != null) {
                LOG.error("Async Kafka delivery failed for topic={} action={} trainer={} reason={}",
                        topic, event.actionType(), event.trainerUsername(), error.getMessage(), error);

                return;
            }

            RecordMetadata metadata = result != null ? result.getRecordMetadata() : null;

            if (metadata != null) {
                LOG.info("Workload message delivered to topic={} partition={} offset={} action={} trainer={}",
                        metadata.topic(), metadata.partition(), metadata.offset(),
                        event.actionType(), event.trainerUsername());
            } else {
                LOG.info("Workload message delivered to topic={} action={} trainer={}",
                        topic, event.actionType(), event.trainerUsername());
            }
        }
    }

    private Void handleFallback(String topic, TrainerWorkloadEvent event, String transactionId, Throwable throwable) {
        try (MDC.MDCCloseable ignored = MDC.putCloseable(TRANSACTION_ID_KEY, transactionId)) {
            LOG.error("Circuit breaker fallback for workload publish: topic={} action={} trainer={} date={} duration={} reason={}",
                    topic, event.actionType(), event.trainerUsername(),
                    event.trainingDate(), event.trainingDuration(), throwable.getMessage(), throwable);

            return null;
        }
    }

    private static ProducerRecord<String, String> buildRecord(String topic,
                                                              String key,
                                                              String payloadJson,
                                                              String serviceToken,
                                                              String transactionId,
                                                              String errorReason) {
        ProducerRecord<String, String> record = new ProducerRecord<>(topic, key, payloadJson);
        record.headers().add(HttpHeaders.AUTHORIZATION, (BEARER_PREFIX_TEMPLATE.formatted(serviceToken)).getBytes(StandardCharsets.UTF_8));
        record.headers().add(TRANSACTION_HEADER, transactionId.getBytes(StandardCharsets.UTF_8));

        if (errorReason != null) {
            record.headers().add(ERROR_HEADER, errorReason.getBytes(StandardCharsets.UTF_8));
        }

        return record;
    }

    private static Optional<String> validateRequiredFields(TrainerWorkloadEvent event) {
        if (event.trainerUsername().isBlank()) {
            return Optional.of(MISSING_REQUIRED_FIELD_TRAINER_USERNAME);
        }

        if (event.trainerFirstName() == null || event.trainerFirstName().isBlank()) {
            return Optional.of(MISSING_REQUIRED_FIELD_TRAINER_FIRST_NAME);
        }

        if (event.trainerLastName() == null || event.trainerLastName().isBlank()) {
            return Optional.of(MISSING_REQUIRED_FIELD_TRAINER_LAST_NAME);
        }

        if (event.trainingDuration() <= 0) {
            return Optional.of(INVALID_REQUIRED_FIELD_TRAINING_DURATION_MUST_BE_POSITIVE);
        }

        return Optional.empty();
    }

    private static String resolveTransactionId() {
        String existing = MDC.get(TRANSACTION_ID_KEY);

        if (existing != null && !existing.isBlank()) {
            return existing.trim();
        }

        return UUID.randomUUID().toString();
    }
}
