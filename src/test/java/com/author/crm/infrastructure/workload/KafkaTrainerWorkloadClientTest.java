package com.author.crm.infrastructure.workload;

import com.author.crm.application.security.JwtClaims;
import com.author.crm.application.workload.TrainerWorkloadEvent;
import com.author.crm.application.workload.WorkloadActionType;
import com.author.crm.infrastructure.security.config.SecurityProperties;
import com.author.crm.infrastructure.security.jwt.JwtService;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.timelimiter.TimeLimiterRegistry;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.header.Header;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.MDC;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JCircuitBreakerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KafkaTrainerWorkloadClientTest {
    private static final JsonMapper JSON_MAPPER = JsonMapper.shared();
    private static final String BASE64_SECRET =
            "Y2hhbmdlLXRoaXMtc2VjcmV0LWtleS1mb3ItcHJvZHVjdGlvbi1hdC1sZWFzdC0zMi1ieXRlcw==";
    private static final String TRANSACTION_ID_KEY = "transactionId";
    private static final String TRANSACTION_ID = "tx-kafka-12345";
    private static final String MAIN_TOPIC = "trainer-workload-events";
    private static final String DLT_TOPIC = "trainer-workload-events.dlt";

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    private WorkloadMessagingProperties properties;
    private JwtService jwtService;
    private CircuitBreakerRegistry circuitBreakerRegistry;
    private KafkaTrainerWorkloadClient client;

    @BeforeEach
    void setUp() {
        properties = new WorkloadMessagingProperties();
        properties.getCircuitBreaker().setSlidingWindowSize(2);
        properties.getCircuitBreaker().setMinimumNumberOfCalls(2);
        properties.getCircuitBreaker().setFailureRateThreshold(50.0f);
        properties.getCircuitBreaker().setWaitDurationInOpenStateSeconds(60L);
        properties.getCircuitBreaker().setCallTimeoutSeconds(5L);

        SecurityProperties securityProperties = new SecurityProperties();
        securityProperties.getJwt().setSecret(BASE64_SECRET);
        securityProperties.getJwt().setExpirationMs(3600000L);
        jwtService = new JwtService(securityProperties, Clock.fixed(Instant.parse("2026-06-15T10:00:00Z"), ZoneOffset.UTC));

        circuitBreakerRegistry = CircuitBreakerRegistry.ofDefaults();
        Resilience4JCircuitBreakerFactory circuitBreakerFactory = new Resilience4JCircuitBreakerFactory(
                circuitBreakerRegistry, TimeLimiterRegistry.ofDefaults(), null);
        new WorkloadMessagingConfig().trainerWorkloadCircuitBreakerCustomizer(properties).customize(circuitBreakerFactory);

        client = new KafkaTrainerWorkloadClient(kafkaTemplate, circuitBreakerFactory, jwtService, properties);
    }

    @AfterEach
    void tearDown() {
        MDC.clear();
    }

    @Test
    @SuppressWarnings("unchecked")
    void publishesWorkloadJsonWithKeyServiceJwtAndPropagatedTransactionId() {
        MDC.put(TRANSACTION_ID_KEY, TRANSACTION_ID);
        TrainerWorkloadEvent event = new TrainerWorkloadEvent(
                "John.Doe", "John", "Doe", true, LocalDate.of(2026, 6, 15), 60, WorkloadActionType.ADD);

        RecordMetadata metadata = new RecordMetadata(new TopicPartition(MAIN_TOPIC, 1), 0L, 42, 0L, 0, 0);
        when(kafkaTemplate.send(any(ProducerRecord.class)))
                .thenReturn(CompletableFuture.completedFuture(new SendResult<>(null, metadata)));

        client.updateWorkload(event);

        ArgumentCaptor<ProducerRecord<String, String>> captor = ArgumentCaptor.forClass(ProducerRecord.class);
        verify(kafkaTemplate).send(captor.capture());

        ProducerRecord<String, String> record = captor.getValue();
        assertEquals(MAIN_TOPIC, record.topic());
        assertEquals("John.Doe", record.key());
        assertEquals(TRANSACTION_ID, headerValue(record, KafkaTrainerWorkloadClient.TRANSACTION_HEADER));
        assertNull(record.headers().lastHeader(KafkaTrainerWorkloadClient.ERROR_HEADER));

        String authHeader = headerValue(record, HttpHeaders.AUTHORIZATION);
        assertNotNull(authHeader);
        assertTrue(authHeader.startsWith("Bearer "));
        JwtClaims claims = jwtService.parseToken(authHeader.substring("Bearer ".length())).orElseThrow();
        assertEquals("gym-crm", claims.username());
        assertEquals(List.of("ROLE_SERVICE"), claims.roles());

        JsonNode json = JSON_MAPPER.readTree(record.value());
        assertEquals("John.Doe", json.path("trainerUsername").asString());
        assertEquals("John", json.path("trainerFirstName").asString());
        assertEquals("Doe", json.path("trainerLastName").asString());
        assertTrue(json.path("isActive").asBoolean());
        assertEquals("2026-06-15", json.path("trainingDate").asString());
        assertEquals(60, json.path("trainingDuration").asInt());
        assertEquals("ADD", json.path("actionType").asString());
    }

    @Test
    @SuppressWarnings("unchecked")
    void generatesTransactionIdHeaderWhenMdcIsEmptyAndHandlesAsyncDeliveryFailureGracefully() {
        TrainerWorkloadEvent event = new TrainerWorkloadEvent(
                "Jane.Coach", "Jane", "Coach", false, LocalDate.of(2026, 7, 1), 45, WorkloadActionType.DELETE);

        CompletableFuture<SendResult<String, String>> failedFuture = new CompletableFuture<>();
        failedFuture.completeExceptionally(new RuntimeException("Broker unavailable"));
        when(kafkaTemplate.send(any(ProducerRecord.class))).thenReturn(failedFuture);

        assertDoesNotThrow(() -> client.updateWorkload(event));

        ArgumentCaptor<ProducerRecord<String, String>> captor = ArgumentCaptor.forClass(ProducerRecord.class);
        verify(kafkaTemplate).send(captor.capture());

        ProducerRecord<String, String> record = captor.getValue();
        assertEquals(MAIN_TOPIC, record.topic());
        String txHeader = headerValue(record, KafkaTrainerWorkloadClient.TRANSACTION_HEADER);
        assertNotNull(txHeader);
        assertFalse(txHeader.isBlank());

        JsonNode json = JSON_MAPPER.readTree(record.value());
        assertEquals("DELETE", json.path("actionType").asString());
        assertFalse(json.path("isActive").asBoolean());
    }

    @Test
    @SuppressWarnings("unchecked")
    void routesInvalidEventMissingRequiredFieldsToDeadLetterTopic() {
        MDC.put(TRANSACTION_ID_KEY, TRANSACTION_ID);
        TrainerWorkloadEvent invalidEvent = new TrainerWorkloadEvent(
                "John.Doe", " ", "Doe", true, LocalDate.of(2026, 6, 15), 60, WorkloadActionType.ADD);

        when(kafkaTemplate.send(any(ProducerRecord.class)))
                .thenReturn(CompletableFuture.completedFuture(null));

        client.updateWorkload(invalidEvent);

        ArgumentCaptor<ProducerRecord<String, String>> captor = ArgumentCaptor.forClass(ProducerRecord.class);
        verify(kafkaTemplate).send(captor.capture());

        ProducerRecord<String, String> record = captor.getValue();
        assertEquals(DLT_TOPIC, record.topic());
        assertEquals("John.Doe", record.key());
        assertEquals(TRANSACTION_ID, headerValue(record, KafkaTrainerWorkloadClient.TRANSACTION_HEADER));
        String errorHeader = headerValue(record, KafkaTrainerWorkloadClient.ERROR_HEADER);
        assertNotNull(errorHeader);
        assertTrue(errorHeader.contains("trainerFirstName"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void opensCircuitBreakerAfterKafkaSendFailuresAndShortCircuitsWithFallback() {
        TrainerWorkloadEvent event = new TrainerWorkloadEvent(
                "John.Doe", "John", "Doe", true, LocalDate.of(2026, 6, 15), 60, WorkloadActionType.ADD);

        when(kafkaTemplate.send(any(ProducerRecord.class)))
                .thenThrow(new RuntimeException("Kafka broker unreachable"));

        assertDoesNotThrow(() -> client.updateWorkload(event));
        assertDoesNotThrow(() -> client.updateWorkload(event));

        CircuitBreaker cb = circuitBreakerRegistry.circuitBreaker(KafkaTrainerWorkloadClient.CIRCUIT_BREAKER_ID);
        assertEquals(CircuitBreaker.State.OPEN, cb.getState());

        // Third call is short-circuited by open circuit breaker and does not invoke kafkaTemplate
        assertDoesNotThrow(() -> client.updateWorkload(event));
        verify(kafkaTemplate, times(2)).send(any(ProducerRecord.class));
    }

    private static String headerValue(ProducerRecord<String, String> record, String headerName) {
        Header header = record.headers().lastHeader(headerName);
        return header != null ? new String(header.value(), StandardCharsets.UTF_8) : null;
    }
}
