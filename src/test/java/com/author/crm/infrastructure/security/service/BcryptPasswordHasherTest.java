package com.author.crm.infrastructure.security.service;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BcryptPasswordHasherTest {
    private static final String RAW_PASSWORD = "MySecretPassword123";
    private static final String WRONG_PASSWORD = "WrongPassword456";
    private static final String BCRYPT_PREFIX = "$2";

    private final BcryptPasswordHasher hasher = new BcryptPasswordHasher(new BCryptPasswordEncoder());

    @Test
    void encodesWithRandomSaltAndVerifiesMatches() {
        String firstHash = hasher.encode(RAW_PASSWORD);
        String secondHash = hasher.encode(RAW_PASSWORD);

        assertTrue(firstHash.startsWith(BCRYPT_PREFIX));
        assertNotEquals(RAW_PASSWORD, firstHash);
        assertNotEquals(firstHash, secondHash);

        assertTrue(hasher.matches(RAW_PASSWORD, firstHash));
        assertTrue(hasher.matches(RAW_PASSWORD, secondHash));
        assertFalse(hasher.matches(WRONG_PASSWORD, firstHash));
        assertFalse(hasher.matches(null, firstHash));
        assertFalse(hasher.matches(RAW_PASSWORD, null));
    }
}
