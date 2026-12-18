package com.author.crm.bdd.support;

import com.author.crm.application.security.JwtClaims;
import com.author.crm.application.security.JwtTokenProvider;
import org.apache.kafka.common.header.Header;
import org.apache.kafka.common.header.Headers;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.author.crm.bdd.support.BddConstants.BEARER_PREFIX;
import static com.author.crm.bdd.support.BddConstants.FIELD_ACTION_TYPE;
import static com.author.crm.bdd.support.BddConstants.FIELD_ADDRESS;
import static com.author.crm.bdd.support.BddConstants.FIELD_DATE_OF_BIRTH;
import static com.author.crm.bdd.support.BddConstants.FIELD_FIRST_NAME;
import static com.author.crm.bdd.support.BddConstants.FIELD_IS_ACTIVE;
import static com.author.crm.bdd.support.BddConstants.FIELD_LAST_NAME;
import static com.author.crm.bdd.support.BddConstants.FIELD_PASSWORD;
import static com.author.crm.bdd.support.BddConstants.FIELD_SPECIALIZATION;
import static com.author.crm.bdd.support.BddConstants.FIELD_TRAINEE_USERNAME;
import static com.author.crm.bdd.support.BddConstants.FIELD_TRAINER_USERNAME;
import static com.author.crm.bdd.support.BddConstants.FIELD_TRAINING_DATE;
import static com.author.crm.bdd.support.BddConstants.FIELD_TRAINING_DURATION;
import static com.author.crm.bdd.support.BddConstants.FIELD_TRAINING_NAME;
import static com.author.crm.bdd.support.BddConstants.FIELD_USERNAME;
import static com.author.crm.bdd.support.BddConstants.ROLE_SERVICE;
import static com.author.crm.bdd.support.BddConstants.SERVICE_SUBJECT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public final class BddSupport {
    private static final JsonMapper JSON = JsonMapper.shared();
    private static final int SHORT_ID_LENGTH = 6;
    private static final String BEARER_HEADER_FORMAT = "%s%s";
    private static final String PREFIXED_ID_FORMAT = "%s-%s";

    private BddSupport() {
    }

    public static JsonMapper jsonMapper() {
        return JSON;
    }

    public static String bearerHeader(String token) {
        return String.format(BEARER_HEADER_FORMAT, BEARER_PREFIX, token);
    }

    public static String prefixedRandomId(String prefix) {
        return String.format(PREFIXED_ID_FORMAT, prefix, UUID.randomUUID());
    }

    public static String shortRandomSuffix() {
        return UUID.randomUUID().toString().substring(0, SHORT_ID_LENGTH);
    }

    public static String headerValue(Headers headers, String headerName) {
        Header header = headers.lastHeader(headerName);
        return header != null ? new String(header.value(), StandardCharsets.UTF_8) : null;
    }

    public static String traineeRegistrationJson(String firstName, String lastName, String dateOfBirth, String address) {
        return JSON.writeValueAsString(Map.of(
                FIELD_FIRST_NAME, firstName,
                FIELD_LAST_NAME, lastName,
                FIELD_DATE_OF_BIRTH, dateOfBirth,
                FIELD_ADDRESS, address
        ));
    }

    public static String trainerRegistrationJson(String firstName, String lastName, long specializationId) {
        return JSON.writeValueAsString(Map.of(
                FIELD_FIRST_NAME, firstName,
                FIELD_LAST_NAME, lastName,
                FIELD_SPECIALIZATION, specializationId
        ));
    }

    public static String trainingCreationJson(String traineeUsername,
                                              String trainerUsername,
                                              String trainingName,
                                              String trainingDate,
                                              int duration) {
        return JSON.writeValueAsString(Map.of(
                FIELD_TRAINEE_USERNAME, traineeUsername,
                FIELD_TRAINER_USERNAME, trainerUsername,
                FIELD_TRAINING_NAME, trainingName,
                FIELD_TRAINING_DATE, trainingDate,
                FIELD_TRAINING_DURATION, duration
        ));
    }

    public static String loginJson(String username, String password) {
        return JSON.writeValueAsString(Map.of(
                FIELD_USERNAME, username,
                FIELD_PASSWORD, password
        ));
    }

    public static void assertValidServiceJwt(String authHeader, JwtTokenProvider jwtTokenProvider) {
        assertNotNull(authHeader);
        assertTrue(authHeader.startsWith(BEARER_PREFIX));
        JwtClaims claims = jwtTokenProvider.parseToken(authHeader.substring(BEARER_PREFIX.length())).orElseThrow();
        assertEquals(SERVICE_SUBJECT, claims.username());
        assertEquals(List.of(ROLE_SERVICE), claims.roles());
    }

    public static void assertWorkloadEventJson(String rawPayload,
                                               String expectedTrainerUsername,
                                               String expectedAction,
                                               int expectedDuration,
                                               String expectedDate) {
        JsonNode payload = JSON.readTree(rawPayload);
        assertEquals(expectedTrainerUsername, payload.path(FIELD_TRAINER_USERNAME).asString());
        assertEquals(expectedAction, payload.path(FIELD_ACTION_TYPE).asString());
        assertEquals(expectedDuration, payload.path(FIELD_TRAINING_DURATION).asInt());
        assertEquals(expectedDate, payload.path(FIELD_TRAINING_DATE).asString());
        assertTrue(payload.path(FIELD_IS_ACTIVE).asBoolean());
    }
}
