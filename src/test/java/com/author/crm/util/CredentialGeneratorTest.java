package com.author.crm.util;

import com.author.crm.application.util.CredentialGenerator;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CredentialGeneratorTest {
    private static final String USERNAME = "John.Smith";
    private static final String PADDED_FIRST_NAME = " John ";
    private static final String PADDED_LAST_NAME = " Smith ";
    private static final String FIRST_TAKEN_USERNAME = "John.Smith1";
    private static final String SECOND_TAKEN_USERNAME = "John.Smith2";
    private static final String AVAILABLE_USERNAME = "John.Smith3";
    private static final String FIRST_NAME = "John";
    private static final String LAST_NAME = "Smith";
    private static final String PASSWORD_PATTERN = "[A-Za-z0-9]{10}";
    private static final int PASSWORD_SAMPLE_COUNT = 20;

    @Test
    void joinsTrimmedNamesWithADot() {
        String username = CredentialGenerator.username(PADDED_FIRST_NAME, PADDED_LAST_NAME, value -> false);

        assertEquals(USERNAME, username);
    }

    @Test
    void incrementsSuffixUntilUsernameIsAvailable() {
        Set<String> existing = Set.of(USERNAME, FIRST_TAKEN_USERNAME, SECOND_TAKEN_USERNAME);

        String username = CredentialGenerator.username(FIRST_NAME, LAST_NAME, existing::contains);

        assertEquals(AVAILABLE_USERNAME, username);
    }

    @Test
    void generatesTenCharacterAlphanumericPasswords() {
        for (int i = 0; i < PASSWORD_SAMPLE_COUNT; i++) {
            String password = CredentialGenerator.password();

            assertTrue(password.matches(PASSWORD_PATTERN));
        }
    }
}
