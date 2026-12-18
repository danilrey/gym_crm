package com.author.crm.presentation.advice;

import com.author.crm.domain.exception.AccessDeniedException;
import com.author.crm.domain.exception.AccountLockedException;
import com.author.crm.domain.exception.ActiveStatusConflictException;
import com.author.crm.domain.exception.AuthenticationException;
import com.author.crm.domain.exception.ResourceNotFoundException;
import com.author.crm.domain.exception.ValidationException;
import com.author.crm.presentation.config.RestTransactionFilter;
import com.author.crm.presentation.config.RestWebConfiguration;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RestExceptionHandlerTest {
    private static final JsonMapper JSON = JsonMapper.shared();
    private static final String TRANSACTION_ID = "tx-12345";
    private static final String TEST_AUTH = "/test/auth";
    private static final String TEST_LOCKED = "/test/locked";
    private static final String ACCOUNT_LOCKED = "Account locked";
    private static final String INVALID_OR_MISSING_CREDENTIALS = "Invalid or missing credentials";
    private static final String DETAIL = "detail";
    private static final String TRANSACTION_ID_PARAM = "transactionId";
    private static final String TEST_FORBIDDEN = "/test/forbidden";
    private static final String ACCESS_DENIED = "Access denied";
    private static final String TEST_NOT_FOUND = "/test/not-found";
    private static final String MISSING_RESOURCE = "Missing resource";
    private static final String TEST_VALIDATION = "/test/validation";
    private static final String INVALID_PERIOD = "Invalid period";
    private static final String TEST_STATUS_CONFLICT = "/test/status-conflict";
    private static final String ALREADY_ACTIVE = "Already active";
    private static final String TEST_DATA_CONFLICT = "/test/data-conflict";
    private static final String THE_REQUEST_CONFLICTS_WITH_EXISTING_DATA = "The request conflicts with existing data";
    private static final String TEST_UNEXPECTED = "/test/unexpected";
    private static final String AN_UNEXPECTED_ERROR_OCCURRED = "An unexpected error occurred";
    private static final String TEST_BODY = "/test/body";
    private static final String INVALID_JSON = "{invalid-json";
    private static final String REQUEST_BODY_IS_MISSING_OR_CONTAINS_INVALID_JSON_OR_FIELD_TYPES = "Request body is missing or contains invalid JSON or field types";
    private static final String NAME_CONTENT = "{\"name\":\"\"}";
    private static final String REQUEST_VALIDATION_FAILED = "Request validation failed";
    private static final String ERRORS = "errors";
    private static final String NAME = "name";
    private static final String FIELD = "field";
    private static final String TEST_PARAM = "/test/param";
    private static final String USERNAME = "username";
    private static final String SPACE = " ";
    private static final String MESSAGE = "message";
    private static final String BAD_CREDENTIALS = "Bad credentials";
    private static final String DUPLICATE_KEY = "Duplicate key";
    private static final String BOOM = "Boom";
    private static final int FIRST_INDEX = 0;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = RestWebConfiguration.createValidator();
        mockMvc = MockMvcBuilders.standaloneSetup(new TestController())
                .setControllerAdvice(new RestExceptionHandler())
                .setValidator(validator)
                .build();
        MDC.put(RestTransactionFilter.TRANSACTION_ID, TRANSACTION_ID);
    }

    @AfterEach
    void tearDown() {
        MDC.clear();
    }

    @Test
    void mapsAuthenticationExceptionToUnauthorizedWithTransactionId() throws Exception {
        MvcResult result = mockMvc.perform(get(TEST_AUTH))
                .andExpect(status().isUnauthorized())
                .andReturn();

        JsonNode body = json(result);
        assertEquals(INVALID_OR_MISSING_CREDENTIALS, body.path(DETAIL).asString());
        assertEquals(TRANSACTION_ID, body.path(TRANSACTION_ID_PARAM).asString());
        assertEquals(INVALID_OR_MISSING_CREDENTIALS,
                result.getRequest().getAttribute(RestTransactionFilter.RESPONSE_MESSAGE));
    }

    @Test
    void mapsAccountLockedExceptionToTooManyRequests() throws Exception {
        MvcResult result = mockMvc.perform(get(TEST_LOCKED))
                .andExpect(status().isTooManyRequests())
                .andReturn();

        assertEquals(ACCOUNT_LOCKED, json(result).path(DETAIL).asString());
    }

    @Test
    void mapsAccessDeniedExceptionToForbidden() throws Exception {
        MvcResult result = mockMvc.perform(get(TEST_FORBIDDEN))
                .andExpect(status().isForbidden())
                .andReturn();

        JsonNode body = json(result);
        assertEquals(ACCESS_DENIED, body.path(DETAIL).asString());
        assertEquals(TRANSACTION_ID, body.path(TRANSACTION_ID_PARAM).asString());
    }

    @Test
    void mapsResourceNotFoundExceptionToNotFound() throws Exception {
        MvcResult result = mockMvc.perform(get(TEST_NOT_FOUND))
                .andExpect(status().isNotFound())
                .andReturn();

        assertEquals(MISSING_RESOURCE, json(result).path(DETAIL).asString());
    }

    @Test
    void mapsValidationExceptionToBadRequest() throws Exception {
        MvcResult result = mockMvc.perform(get(TEST_VALIDATION))
                .andExpect(status().isBadRequest())
                .andReturn();

        assertEquals(INVALID_PERIOD, json(result).path(DETAIL).asString());
    }

    @Test
    void mapsActiveStatusConflictAndDataIntegrityViolationToConflict() throws Exception {
        MvcResult statusResult = mockMvc.perform(get(TEST_STATUS_CONFLICT))
                .andExpect(status().isConflict())
                .andReturn();
        assertEquals(ALREADY_ACTIVE, json(statusResult).path(DETAIL).asString());

        MvcResult dataResult = mockMvc.perform(get(TEST_DATA_CONFLICT))
                .andExpect(status().isConflict())
                .andReturn();
        assertEquals(THE_REQUEST_CONFLICTS_WITH_EXISTING_DATA, json(dataResult).path(DETAIL).asString());
    }

    @Test
    void mapsUnexpectedExceptionToInternalServerError() throws Exception {
        MvcResult result = mockMvc.perform(get(TEST_UNEXPECTED))
                .andExpect(status().isInternalServerError())
                .andReturn();

        assertEquals(AN_UNEXPECTED_ERROR_OCCURRED, json(result).path(DETAIL).asString());
    }

    @Test
    void mapsUnreadableBodyToBadRequest() throws Exception {
        MvcResult result = mockMvc.perform(post(TEST_BODY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(INVALID_JSON))
                .andExpect(status().isBadRequest())
                .andReturn();

        assertEquals(REQUEST_BODY_IS_MISSING_OR_CONTAINS_INVALID_JSON_OR_FIELD_TYPES,
                json(result).path(DETAIL).asString());
    }

    @Test
    void mapsBodyAndRequestParamValidationErrorsConsistently() throws Exception {
        MvcResult bodyResult = mockMvc.perform(post(TEST_BODY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(NAME_CONTENT))
                .andExpect(status().isBadRequest())
                .andReturn();

        JsonNode bodyJson = json(bodyResult);
        assertEquals(REQUEST_VALIDATION_FAILED, bodyJson.path(DETAIL).asString());
        assertEquals(NAME, bodyJson.path(ERRORS).get(FIRST_INDEX).path(FIELD).asString());

        MvcResult paramResult = mockMvc.perform(get(TEST_PARAM).param(USERNAME, SPACE))
                .andExpect(status().isBadRequest())
                .andReturn();

        JsonNode paramJson = json(paramResult);
        assertEquals(REQUEST_VALIDATION_FAILED, paramJson.path(DETAIL).asString());
        assertTrue(paramJson.path(ERRORS).isArray());
        assertFalse(paramJson.path(ERRORS).isEmpty());
        assertFalse(paramJson.path(ERRORS).get(FIRST_INDEX).path(MESSAGE).asString().isBlank());
    }

    private static JsonNode json(MvcResult result) throws Exception {
        return JSON.readTree(result.getResponse().getContentAsString());
    }

    @RestController
    static class TestController {
        @GetMapping(TEST_AUTH)
        void auth() {
            throw new AuthenticationException(BAD_CREDENTIALS);
        }

        @GetMapping(TEST_LOCKED)
        void locked() {
            throw new AccountLockedException(ACCOUNT_LOCKED);
        }

        @GetMapping(TEST_FORBIDDEN)
        void forbidden() {
            throw new AccessDeniedException(ACCESS_DENIED);
        }

        @GetMapping(TEST_NOT_FOUND)
        void notFound() {
            throw new ResourceNotFoundException(MISSING_RESOURCE);
        }

        @GetMapping(TEST_VALIDATION)
        void validation() {
            throw new ValidationException(INVALID_PERIOD);
        }

        @GetMapping(TEST_STATUS_CONFLICT)
        void statusConflict() {
            throw new ActiveStatusConflictException(ALREADY_ACTIVE);
        }

        @GetMapping(TEST_DATA_CONFLICT)
        void dataConflict() {
            throw new DataIntegrityViolationException(DUPLICATE_KEY);
        }

        @GetMapping(TEST_UNEXPECTED)
        void unexpected() {
            throw new RuntimeException(BOOM);
        }

        @PostMapping(TEST_BODY)
        void body(@Valid @RequestBody Payload payload) {
        }

        @GetMapping(TEST_PARAM)
        void param(@RequestParam(USERNAME) @NotBlank String username) {
        }
    }

    record Payload(@NotBlank String name) {
    }
}
