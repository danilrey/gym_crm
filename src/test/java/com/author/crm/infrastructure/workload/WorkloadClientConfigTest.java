package com.author.crm.infrastructure.workload;

import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.timelimiter.TimeLimiterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JCircuitBreakerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorkloadClientConfigTest {
    private final WorkloadClientConfig config = new WorkloadClientConfig();

    @Test
    void createsLoadBalancedRestClientAndResilience4jCustomizer() {
        WorkloadClientProperties properties = new WorkloadClientProperties();
        properties.setServiceName("trainer-workload-service");
        properties.setConnectTimeoutMs(1500);
        properties.setReadTimeoutMs(2500);
        properties.getCircuitBreaker().setSlidingWindowSize(8);
        properties.getCircuitBreaker().setMinimumNumberOfCalls(4);
        properties.getCircuitBreaker().setFailureRateThreshold(40.0f);

        RestClient.Builder defaultBuilder = config.restClientBuilder();
        RestClient.Builder builder = config.loadBalancedRestClientBuilder(properties);
        RestClient restClient = config.trainerWorkloadRestClient(builder, properties);

        assertNotNull(defaultBuilder);
        assertNotNull(builder);
        assertNotNull(restClient);

        CircuitBreakerRegistry cbRegistry = CircuitBreakerRegistry.ofDefaults();
        Resilience4JCircuitBreakerFactory factory = new Resilience4JCircuitBreakerFactory(
                cbRegistry, TimeLimiterRegistry.ofDefaults(), null);
        config.trainerWorkloadCircuitBreakerCustomizer(properties).customize(factory);
        factory.create(RestTrainerWorkloadClient.CIRCUIT_BREAKER_ID).run(() -> "ok");

        var cbConfig = cbRegistry.circuitBreaker(RestTrainerWorkloadClient.CIRCUIT_BREAKER_ID).getCircuitBreakerConfig();
        assertEquals(8, cbConfig.getSlidingWindowSize());
        assertEquals(4, cbConfig.getMinimumNumberOfCalls());
        assertEquals(40.0f, cbConfig.getFailureRateThreshold());
    }

    @Test
    void applicationPropertiesConfiguresEurekaAndWorkloadCircuitBreaker() throws IOException {
        Properties props = new Properties();
        try (InputStream in = new ClassPathResource("application.properties").getInputStream()) {
            props.load(in);
        }

        assertTrue(props.containsKey("eureka.client.service-url.defaultZone"));
        assertTrue(props.containsKey("eureka.client.register-with-eureka"));
        assertTrue(props.containsKey("eureka.client.fetch-registry"));
        assertEquals("${WORKLOAD_SERVICE_NAME:trainer-workload-service}", props.getProperty("gym.workload.service-name"));
        assertEquals("${WORKLOAD_SERVICE_ENDPOINT:/api/workloads}", props.getProperty("gym.workload.endpoint"));
        assertTrue(props.containsKey("gym.workload.circuit-breaker.failure-rate-threshold"));
    }
}
