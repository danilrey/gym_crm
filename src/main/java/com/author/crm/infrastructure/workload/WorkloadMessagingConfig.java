package com.author.crm.infrastructure.workload;

import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.timelimiter.TimeLimiterConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JCircuitBreakerFactory;
import org.springframework.cloud.client.circuitbreaker.Customizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

import java.time.Duration;

@Configuration
@EnableConfigurationProperties(WorkloadMessagingProperties.class)
public class WorkloadMessagingConfig {

    @Bean
    public NewTopic trainerWorkloadTopic(WorkloadMessagingProperties properties) {
        WorkloadMessagingProperties.Kafka kafka = properties.getKafka();

        return TopicBuilder.name(kafka.getTopic())
                .partitions(kafka.getPartitions())
                .replicas(kafka.getReplicas())
                .build();
    }

    @Bean
    public NewTopic trainerWorkloadDltTopic(WorkloadMessagingProperties properties) {
        WorkloadMessagingProperties.Kafka kafka = properties.getKafka();

        return TopicBuilder.name(kafka.getDltTopic())
                .partitions(kafka.getPartitions())
                .replicas(kafka.getReplicas())
                .build();
    }

    @Bean
    public Customizer<Resilience4JCircuitBreakerFactory> trainerWorkloadCircuitBreakerCustomizer(
            WorkloadMessagingProperties properties) {
        WorkloadMessagingProperties.CircuitBreaker cbProps = properties.getCircuitBreaker();

        CircuitBreakerConfig circuitBreakerConfig = CircuitBreakerConfig.custom()
                .slidingWindowSize(cbProps.getSlidingWindowSize())
                .minimumNumberOfCalls(cbProps.getMinimumNumberOfCalls())
                .failureRateThreshold(cbProps.getFailureRateThreshold())
                .waitDurationInOpenState(Duration.ofSeconds(cbProps.getWaitDurationInOpenStateSeconds()))
                .permittedNumberOfCallsInHalfOpenState(cbProps.getPermittedCallsInHalfOpenState())
                .build();

        TimeLimiterConfig timeLimiterConfig = TimeLimiterConfig.custom()
                .timeoutDuration(Duration.ofSeconds(cbProps.getCallTimeoutSeconds()))
                .build();

        return factory -> factory.configure(
                builder -> builder
                        .circuitBreakerConfig(circuitBreakerConfig)
                        .timeLimiterConfig(timeLimiterConfig),
                KafkaTrainerWorkloadClient.CIRCUIT_BREAKER_ID);
    }
}
