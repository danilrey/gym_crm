package com.author.crm.infrastructure.security.service;

import com.author.crm.infrastructure.security.config.SecurityProperties;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryBruteForceProtectorTest {
    private static final String USERNAME = "Ada.Smith";
    private static final String OTHER_USERNAME = "John.Coach";
    private static final int MAX_ATTEMPTS = 3;
    private static final long LOCK_MINUTES = 5L;
    private static final long FOUR_MINUTES = 4L;
    private static final long ONE_MINUTE = 1L;
    private static final Instant START_TIME = Instant.parse("2026-06-15T10:00:00Z");

    @Test
    void blocksUserForFiveMinutesAfterThreeUnsuccessfulLoginsAndUnblocksAfterwards() {
        MutableClock clock = new MutableClock(START_TIME);
        InMemoryBruteForceProtector protector = new InMemoryBruteForceProtector(properties(), clock);

        assertFalse(protector.isBlocked(USERNAME));

        protector.recordFailure(USERNAME);
        assertFalse(protector.isBlocked(USERNAME));

        protector.recordFailure(USERNAME);
        assertFalse(protector.isBlocked(USERNAME));

        protector.recordFailure(USERNAME);
        assertTrue(protector.isBlocked(USERNAME));
        assertFalse(protector.isBlocked(OTHER_USERNAME));

        clock.advance(Duration.ofMinutes(FOUR_MINUTES));
        assertTrue(protector.isBlocked(USERNAME));

        clock.advance(Duration.ofMinutes(ONE_MINUTE));
        assertFalse(protector.isBlocked(USERNAME));
    }

    @Test
    void resetsFailureCounterOnSuccessfulLogin() {
        MutableClock clock = new MutableClock(START_TIME);
        InMemoryBruteForceProtector protector = new InMemoryBruteForceProtector(properties(), clock);

        protector.recordFailure(USERNAME);
        protector.recordFailure(USERNAME);
        protector.recordSuccess(USERNAME);

        protector.recordFailure(USERNAME);
        protector.recordFailure(USERNAME);
        assertFalse(protector.isBlocked(USERNAME));

        protector.recordFailure(USERNAME);
        assertTrue(protector.isBlocked(USERNAME));
    }

    private static SecurityProperties properties() {
        SecurityProperties props = new SecurityProperties();
        props.getBruteForce().setMaxAttempts(MAX_ATTEMPTS);
        props.getBruteForce().setLockDurationMinutes(LOCK_MINUTES);

        return props;
    }

    private static final class MutableClock extends Clock {
        private Instant current;

        private MutableClock(Instant initial) {
            this.current = initial;
        }

        void advance(Duration duration) {
            this.current = this.current.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return current;
        }
    }
}
