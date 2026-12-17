package com.author.crm.infrastructure.workload;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "gym.workload")
public class WorkloadClientProperties {
    private String serviceName = "trainer-workload-service";
    private String endpoint = "/api/workloads";
    private String serviceTokenSubject = "gym-crm";
    private String serviceTokenRole = "ROLE_SERVICE";
    private int connectTimeoutMs = 2000;
    private int readTimeoutMs = 3000;
    private CircuitBreaker circuitBreaker = new CircuitBreaker();

    public String getServiceName() {
        return serviceName;
    }

    public void setServiceName(String serviceName) {
        this.serviceName = serviceName;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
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

    public int getConnectTimeoutMs() {
        return connectTimeoutMs;
    }

    public void setConnectTimeoutMs(int connectTimeoutMs) {
        this.connectTimeoutMs = connectTimeoutMs;
    }

    public int getReadTimeoutMs() {
        return readTimeoutMs;
    }

    public void setReadTimeoutMs(int readTimeoutMs) {
        this.readTimeoutMs = readTimeoutMs;
    }

    public CircuitBreaker getCircuitBreaker() {
        return circuitBreaker;
    }

    public void setCircuitBreaker(CircuitBreaker circuitBreaker) {
        this.circuitBreaker = circuitBreaker;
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
