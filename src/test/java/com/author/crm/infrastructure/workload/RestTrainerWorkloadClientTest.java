package com.author.crm.infrastructure.workload;

import com.author.crm.application.security.JwtClaims;
import com.author.crm.application.workload.TrainerWorkloadEvent;
import com.author.crm.application.workload.WorkloadActionType;
import com.author.crm.infrastructure.security.config.SecurityProperties;
import com.author.crm.infrastructure.security.jwt.JwtService;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.timelimiter.TimeLimiterRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JCircuitBreakerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class RestTrainerWorkloadClientTest {
    private static final String BASE64_SECRET =
            "Y2hhbmdlLXRoaXMtc2VjcmV0LWtleS1mb3ItcHJvZHVjdGlvbi1hdC1sZWFzdC0zMi1ieXRlcw==";
    private static final String TRANSACTION_ID_KEY = "transactionId";
    private static final String TRANSACTION_HEADER = "X-Transaction-Id";
    private static final String EXPECTED_URL = "http://trainer-workload-service/api/workloads";
    private static final String TRANSACTION_ID = "tx-12345-abcde";

    private WorkloadClientProperties properties;
    private JwtService jwtService;
    private CircuitBreakerRegistry circuitBreakerRegistry;
    private MockRestServiceServer mockServer;
    private RestTrainerWorkloadClient client;

    @BeforeEach
    void setUp() {
        properties = new WorkloadClientProperties();
        properties.getCircuitBreaker().setSlidingWindowSize(2);
        properties.getCircuitBreaker().setMinimumNumberOfCalls(2);
        properties.getCircuitBreaker().setFailureRateThreshold(50.0f);
        properties.getCircuitBreaker().setWaitDurationInOpenStateSeconds(60L);
        properties.getCircuitBreaker().setCallTimeoutSeconds(5L);

        SecurityProperties securityProperties = new SecurityProperties();
        securityProperties.getJwt().setSecret(BASE64_SECRET);
        securityProperties.getJwt().setExpirationMs(3600000L);
        jwtService = new JwtService(securityProperties, Clock.fixed(Instant.parse("2026-06-15T10:00:00Z"), ZoneOffset.UTC));

        RestClient.Builder builder = RestClient.builder().baseUrl("http://" + properties.getServiceName());
        mockServer = MockRestServiceServer.bindTo(builder).build();

        circuitBreakerRegistry = CircuitBreakerRegistry.ofDefaults();
        Resilience4JCircuitBreakerFactory circuitBreakerFactory = new Resilience4JCircuitBreakerFactory(
                circuitBreakerRegistry, TimeLimiterRegistry.ofDefaults(), null);
        new WorkloadClientConfig().trainerWorkloadCircuitBreakerCustomizer(properties).customize(circuitBreakerFactory);

        client = new RestTrainerWorkloadClient(builder.build(), circuitBreakerFactory, jwtService, properties);
    }

    @AfterEach
    void tearDown() {
        MDC.clear();
    }

    @Test
    void sendsWorkloadPayloadWithValidServiceJwtAndPropagatedTransactionId() {
        MDC.put(TRANSACTION_ID_KEY, TRANSACTION_ID);
        TrainerWorkloadEvent event = new TrainerWorkloadEvent(
                "John.Doe", "John", "Doe", true, LocalDate.of(2026, 6, 15), 60, WorkloadActionType.ADD);

        mockServer.expect(requestTo(EXPECTED_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(TRANSACTION_HEADER, TRANSACTION_ID))
                .andExpect(request -> {
                    String auth = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
                    assertNotNull(auth);
                    assertTrue(auth.startsWith("Bearer "));
                    JwtClaims claims = jwtService.parseToken(auth.substring("Bearer ".length())).orElseThrow();
                    assertEquals("gym-crm", claims.username());
                    assertEquals(List.of("ROLE_SERVICE"), claims.roles());
                })
                .andExpect(jsonPath("$.trainerUsername").value("John.Doe"))
                .andExpect(jsonPath("$.trainerFirstName").value("John"))
                .andExpect(jsonPath("$.trainerLastName").value("Doe"))
                .andExpect(jsonPath("$.isActive").value(true))
                .andExpect(jsonPath("$.trainingDate").value("2026-06-15"))
                .andExpect(jsonPath("$.trainingDuration").value(60))
                .andExpect(jsonPath("$.actionType").value("ADD"))
                .andRespond(withSuccess("", MediaType.APPLICATION_JSON));

        client.updateWorkload(event);

        mockServer.verify();
    }

    @Test
    void generatesTransactionIdHeaderWhenMdcIsEmpty() {
        TrainerWorkloadEvent event = new TrainerWorkloadEvent(
                "Jane.Coach", "Jane", "Coach", false, LocalDate.of(2026, 7, 1), 45, WorkloadActionType.DELETE);

        mockServer.expect(requestTo(EXPECTED_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(request -> {
                    String txHeader = request.getHeaders().getFirst(TRANSACTION_HEADER);
                    assertNotNull(txHeader);
                    assertFalse(txHeader.isBlank());
                })
                .andExpect(jsonPath("$.actionType").value("DELETE"))
                .andExpect(jsonPath("$.isActive").value(false))
                .andRespond(withSuccess());

        client.updateWorkload(event);

        mockServer.verify();
    }

    @Test
    void opensCircuitBreakerAfterFailuresAndShortCircuitsWithFallback() {
        TrainerWorkloadEvent event = new TrainerWorkloadEvent(
                "John.Doe", "John", "Doe", true, LocalDate.of(2026, 6, 15), 60, WorkloadActionType.ADD);

        mockServer.expect(requestTo(EXPECTED_URL)).andRespond(withServerError());
        mockServer.expect(requestTo(EXPECTED_URL)).andRespond(withServerError());

        assertDoesNotThrow(() -> client.updateWorkload(event));
        assertDoesNotThrow(() -> client.updateWorkload(event));

        CircuitBreaker cb = circuitBreakerRegistry.circuitBreaker(RestTrainerWorkloadClient.CIRCUIT_BREAKER_ID);
        assertEquals(CircuitBreaker.State.OPEN, cb.getState());

        // Third call is short-circuited by open circuit breaker and does not hit mockServer
        assertDoesNotThrow(() -> client.updateWorkload(event));
        mockServer.verify();
    }
}
