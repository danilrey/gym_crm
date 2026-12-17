package com.author.crm.infrastructure.security.jwt;

import com.author.crm.application.security.JwtClaims;
import com.author.crm.domain.model.UserRole;
import com.author.crm.infrastructure.security.config.SecurityProperties;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {
    private static final String USERNAME = "Ada.Smith";
    private static final String VALID_SECRET_RAW = "0123456789abcdef0123456789abcdef";
    private static final String WEAK_SECRET_RAW = "short-secret";
    private static final String TAMPERED_SUFFIX = "tampered";
    private static final String BLANK_SECRET = "   ";
    private static final long ONE_HOUR_MS = 3_600_000L;
    private static final long TWO_HOURS_SECONDS = 7_200L;
    private static final Instant START_TIME = Instant.parse("2026-06-15T10:00:00Z");

    @Test
    void generatesAndParsesValidJwtTokenWithClaims() {
        Clock clock = Clock.fixed(START_TIME, ZoneOffset.UTC);
        JwtService jwtService = new JwtService(properties(encodeBase64(VALID_SECRET_RAW)), clock);

        String token = jwtService.generateToken(USERNAME, List.of(UserRole.TRAINEE.getAuthority()));
        Optional<JwtClaims> parsed = jwtService.parseToken(token);

        assertTrue(parsed.isPresent());
        assertEquals(USERNAME, parsed.get().username());
        assertEquals(List.of(UserRole.TRAINEE.getAuthority()), parsed.get().roles());
        assertFalse(parsed.get().tokenId().isBlank());
        assertEquals(START_TIME.plusMillis(ONE_HOUR_MS), parsed.get().expiresAt());
    }

    @Test
    void rejectsExpiredAndTamperedTokens() {
        Clock issuedClock = Clock.fixed(START_TIME, ZoneOffset.UTC);
        Clock expiredClock = Clock.fixed(START_TIME.plusSeconds(TWO_HOURS_SECONDS), ZoneOffset.UTC);
        SecurityProperties props = properties(encodeBase64(VALID_SECRET_RAW));

        String token = new JwtService(props, issuedClock)
                .generateToken(USERNAME, List.of(UserRole.TRAINER.getAuthority()));

        assertTrue(new JwtService(props, expiredClock).parseToken(token).isEmpty());
        assertTrue(new JwtService(props, issuedClock).parseToken(token + TAMPERED_SUFFIX).isEmpty());
        assertTrue(new JwtService(props, issuedClock).parseToken(null).isEmpty());
    }

    @Test
    void rejectsBlankOrWeakSecretKey() {
        Clock clock = Clock.fixed(START_TIME, ZoneOffset.UTC);

        assertThrows(IllegalArgumentException.class,
                () -> new JwtService(properties(BLANK_SECRET), clock));
        assertThrows(IllegalArgumentException.class,
                () -> new JwtService(properties(encodeBase64(WEAK_SECRET_RAW)), clock));
    }

    private static SecurityProperties properties(String secret) {
        SecurityProperties props = new SecurityProperties();
        props.getJwt().setSecret(secret);
        props.getJwt().setExpirationMs(JwtServiceTest.ONE_HOUR_MS);

        return props;
    }

    private static String encodeBase64(String value) {
        return Base64.getEncoder().encodeToString(value.getBytes());
    }
}
