package com.author.crm.infrastructure.workload;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "gym.workload")
public class WorkloadMessagingProperties {
    private Kafka kafka = new Kafka();
    private String serviceTokenSubject = "gym-crm";
    private String serviceTokenRole = "ROLE_SERVICE";
    private CircuitBreaker circuitBreaker = new CircuitBreaker();

    public Kafka getKafka() {
        return kafka;
    }

    public void setKafka(Kafka kafka) {
        this.kafka = kafka;
    }

    public String getServiceTokenSubject() {
        return serviceTokenSubject;
    }

    public void setServiceTokenSubject(String serviceTokenSubject) {
        this.serviceTokenSubject = serviceTokenSubject;
    }

    public String getServiceTokenRole() {
        return serviceTokenRole;
    }

    public void setServiceTokenRole(String serviceTokenRole) {
        this.serviceTokenRole = serviceTokenRole;
    }

    public CircuitBreaker getCircuitBreaker() {
        return circuitBreaker;
    }

    public void setCircuitBreaker(CircuitBreaker circuitBreaker) {
        this.circuitBreaker = circuitBreaker;
    }

    public static class Kafka {
        private String topic = "trainer-workload-events";
        private String dltTopic = "trainer-workload-events.dlt";
        private int partitions = 3;
        private int replicas = 1;

        public String getTopic() {
            return topic;
        }

        public void setTopic(String topic) {
            this.topic = topic;
        }

        public String getDltTopic() {
            return dltTopic;
        }

        public void setDltTopic(String dltTopic) {
            this.dltTopic = dltTopic;
        }

        public int getPartitions() {
            return partitions;
        }

        public void setPartitions(int partitions) {
            this.partitions = partitions;
        }

        public int getReplicas() {
            return replicas;
        }

        public void setReplicas(int replicas) {
            this.replicas = replicas;
        }
    }

    public static class CircuitBreaker {
        private int slidingWindowSize = 10;
        private int minimumNumberOfCalls = 5;
        private float failureRateThreshold = 50.0f;
        private long waitDurationInOpenStateSeconds = 30L;
        private int permittedCallsInHalfOpenState = 3;
        private long callTimeoutSeconds = 4L;

        public int getSlidingWindowSize() {
            return slidingWindowSize;
        }

        public void setSlidingWindowSize(int slidingWindowSize) {
            this.slidingWindowSize = slidingWindowSize;
        }

        public int getMinimumNumberOfCalls() {
            return minimumNumberOfCalls;
        }

        public void setMinimumNumberOfCalls(int minimumNumberOfCalls) {
            this.minimumNumberOfCalls = minimumNumberOfCalls;
        }

        public float getFailureRateThreshold() {
            return failureRateThreshold;
        }

        public void setFailureRateThreshold(float failureRateThreshold) {
            this.failureRateThreshold = failureRateThreshold;
        }

        public long getWaitDurationInOpenStateSeconds() {
            return waitDurationInOpenStateSeconds;
        }

        public void setWaitDurationInOpenStateSeconds(long waitDurationInOpenStateSeconds) {
            this.waitDurationInOpenStateSeconds = waitDurationInOpenStateSeconds;
        }

        public int getPermittedCallsInHalfOpenState() {
            return permittedCallsInHalfOpenState;
        }

        public void setPermittedCallsInHalfOpenState(int permittedCallsInHalfOpenState) {
            this.permittedCallsInHalfOpenState = permittedCallsInHalfOpenState;
        }

        public long getCallTimeoutSeconds() {
            return callTimeoutSeconds;
        }

        public void setCallTimeoutSeconds(long callTimeoutSeconds) {
            this.callTimeoutSeconds = callTimeoutSeconds;
        }
    }
}
