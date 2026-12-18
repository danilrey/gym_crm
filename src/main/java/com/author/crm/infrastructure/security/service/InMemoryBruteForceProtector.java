package com.author.crm.infrastructure.security.service;

import com.author.crm.application.security.BruteForceProtector;
import com.author.crm.infrastructure.security.config.SecurityProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Component
public class InMemoryBruteForceProtector implements BruteForceProtector {
    private static final Logger LOG = LoggerFactory.getLogger(InMemoryBruteForceProtector.class);
    private static final int INITIAL_FAILURE_COUNT = 1;
    private static final int INCREMENT_STEP = 1;

    private final int maxAttempts;
    private final Duration lockDuration;
    private final Clock clock;
    private final ConcurrentMap<String, AttemptState> attempts = new ConcurrentHashMap<>();

    public InMemoryBruteForceProtector(SecurityProperties securityProperties, Clock clock) {
        this.maxAttempts = securityProperties.getBruteForce().getMaxAttempts();
        this.lockDuration = Duration.ofMinutes(securityProperties.getBruteForce().getLockDurationMinutes());
        this.clock = clock;
    }

    @Override
    public boolean isBlocked(String username) {
        if (username == null || username.isBlank()) {
            return false;
        }

        AttemptState state = attempts.get(username);
        if (state == null || state.lockedUntil() == null) {
            return false;
        }

        Instant now = clock.instant();
        if (now.isBefore(state.lockedUntil())) {
            return true;
        }

        attempts.remove(username, state);

        return false;
    }

    @Override
    public void recordFailure(String username) {
        if (username == null || username.isBlank()) {
            return;
        }

        Instant now = clock.instant();
        attempts.compute(username, (key, existing) -> {
            if (existing != null && existing.lockedUntil() != null && now.isBefore(existing.lockedUntil())) {
                return existing;
            }

            int nextCount = (existing == null || existing.lockedUntil() != null)
                    ? INITIAL_FAILURE_COUNT
                    : existing.failedCount() + INCREMENT_STEP;

            if (nextCount >= maxAttempts) {
                Instant lockedUntil = now.plus(lockDuration);

                LOG.warn("Blocking user {} until {} after {} failed login attempts",
                        username, lockedUntil, nextCount);

                return new AttemptState(nextCount, lockedUntil);
            }

            return new AttemptState(nextCount, null);
        });
    }

    @Override
    public void recordSuccess(String username) {
        if (username == null || username.isBlank()) {
            return;
        }

        attempts.remove(username);
    }

    private record AttemptState(int failedCount, Instant lockedUntil) {
    }
}
