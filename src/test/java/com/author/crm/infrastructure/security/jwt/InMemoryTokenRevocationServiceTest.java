package com.author.crm.infrastructure.security.jwt;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryTokenRevocationServiceTest {
    private static final String TOKEN_ID = "jti-123";
    private static final String OTHER_TOKEN_ID = "jti-456";
    private static final long TOKEN_TTL_SECONDS = 60L;
    private static final long PAST_SECONDS = 10L;
    private static final Instant START_TIME = Instant.parse("2026-06-15T10:00:00Z");

    @Test
    void tracksRevokedTokensUntilExpiration() {
        MutableClock clock = new MutableClock(START_TIME);
        InMemoryTokenRevocationService service = new InMemoryTokenRevocationService(clock);

        Instant expiresAt = START_TIME.plusSeconds(TOKEN_TTL_SECONDS);
        service.revoke(TOKEN_ID, expiresAt);

        assertTrue(service.isRevoked(TOKEN_ID));
        assertFalse(service.isRevoked(OTHER_TOKEN_ID));

        clock.advance(Duration.ofSeconds(TOKEN_TTL_SECONDS));
        assertFalse(service.isRevoked(TOKEN_ID));
    }

    @Test
    void ignoresAlreadyExpiredOrBlankTokenIds() {
        MutableClock clock = new MutableClock(START_TIME);
        InMemoryTokenRevocationService service = new InMemoryTokenRevocationService(clock);

        service.revoke(TOKEN_ID, START_TIME.minusSeconds(PAST_SECONDS));
        service.revoke(null, START_TIME.plusSeconds(TOKEN_TTL_SECONDS));

        assertFalse(service.isRevoked(TOKEN_ID));
        assertFalse(service.isRevoked(null));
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
