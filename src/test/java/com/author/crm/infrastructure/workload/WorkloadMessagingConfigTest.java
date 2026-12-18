package com.author.crm.infrastructure.workload;

import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.timelimiter.TimeLimiterRegistry;
import org.apache.kafka.clients.admin.NewTopic;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JCircuitBreakerFactory;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorkloadMessagingConfigTest {
    private final WorkloadMessagingConfig config = new WorkloadMessagingConfig();

    @Test
    void createsMainAndDeadLetterTopicsAndResilience4jCustomizer() {
        WorkloadMessagingProperties properties = new WorkloadMessagingProperties();
        properties.getKafka().setTopic("trainer-workload-events");
        properties.getKafka().setDltTopic("trainer-workload-events.dlt");
        properties.getKafka().setPartitions(3);
        properties.getKafka().setReplicas(1);
        properties.getCircuitBreaker().setSlidingWindowSize(8);
        properties.getCircuitBreaker().setMinimumNumberOfCalls(4);
        properties.getCircuitBreaker().setFailureRateThreshold(40.0f);

        NewTopic mainTopic = config.trainerWorkloadTopic(properties);
        NewTopic dltTopic = config.trainerWorkloadDltTopic(properties);

        assertEquals("trainer-workload-events", mainTopic.name());
        assertEquals(3, mainTopic.numPartitions());
        assertEquals((short) 1, mainTopic.replicationFactor());
        assertEquals("trainer-workload-events.dlt", dltTopic.name());
        assertEquals(3, dltTopic.numPartitions());
        assertEquals((short) 1, dltTopic.replicationFactor());

        CircuitBreakerRegistry cbRegistry = CircuitBreakerRegistry.ofDefaults();
        Resilience4JCircuitBreakerFactory factory = new Resilience4JCircuitBreakerFactory(
                cbRegistry, TimeLimiterRegistry.ofDefaults(), null);
        config.trainerWorkloadCircuitBreakerCustomizer(properties).customize(factory);
        factory.create(KafkaTrainerWorkloadClient.CIRCUIT_BREAKER_ID).run(() -> "ok");

        var cbConfig = cbRegistry.circuitBreaker(KafkaTrainerWorkloadClient.CIRCUIT_BREAKER_ID).getCircuitBreakerConfig();
        assertEquals(8, cbConfig.getSlidingWindowSize());
        assertEquals(4, cbConfig.getMinimumNumberOfCalls());
        assertEquals(40.0f, cbConfig.getFailureRateThreshold());
    }

    @Test
    void applicationPropertiesConfiguresKafkaTopicsEurekaAndCircuitBreaker() throws IOException {
        Properties props = new Properties();
        try (InputStream in = new ClassPathResource("application.properties").getInputStream()) {
            props.load(in);
        }

        assertTrue(props.containsKey("eureka.client.service-url.defaultZone"));
        assertTrue(props.containsKey("spring.kafka.bootstrap-servers"));
        assertEquals("${WORKLOAD_KAFKA_TOPIC:trainer-workload-events}", props.getProperty("gym.workload.kafka.topic"));
        assertEquals("${WORKLOAD_KAFKA_DLT_TOPIC:trainer-workload-events.dlt}", props.getProperty("gym.workload.kafka.dlt-topic"));
        assertTrue(props.containsKey("gym.workload.circuit-breaker.failure-rate-threshold"));
    }
}
