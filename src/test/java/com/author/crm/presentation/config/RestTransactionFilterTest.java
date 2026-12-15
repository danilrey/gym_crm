package com.author.crm.presentation.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RestTransactionFilterTest {
    private static final String INCOMING_TRANSACTION_ID = "downstream-tx-42";
    private static final String PADDED_TRANSACTION_ID = "  " + INCOMING_TRANSACTION_ID + "  ";
    private static final String BLANK_TRANSACTION_ID = "   ";
    private static final String METHOD_GET = "GET";
    private static final String METHOD_POST = "POST";
    private static final String TRAINEES_PATH = "/api/trainees";
    private static final String HEALTH_PATH = "/health";
    private static final String TRAINING_TYPES_PATH = "/api/training-types";
    private static final String PASSWORD_PATH = "/api/auth/password";
    private static final String QUERY_STRING = "username=Ada.Smith&ignored=1";
    private static final String USERNAME_PARAM = "username";
    private static final String USERNAME = "Ada.Smith";
    private static final String SENSITIVE_JSON = "{\"username\":\"Ada.Smith\",\"oldPassword\":\"old123\",\"newPassword\":\"new456\",\"nested\":{\"password\":\"secret\"}}";
    private static final String EXPECTED_USERNAME_FIELD = "\"username\":\"Ada.Smith\"";
    private static final String EXPECTED_MASKED_OLD_PASSWORD = "\"oldPassword\":\"***\"";
    private static final String EXPECTED_MASKED_NEW_PASSWORD = "\"newPassword\":\"***\"";
    private static final String EXPECTED_MASKED_PASSWORD = "\"password\":\"***\"";
    private static final String OLD_PASSWORD_VALUE = "old123";
    private static final String NEW_PASSWORD_VALUE = "new456";
    private static final String SECRET_VALUE = "secret";
    private static final String NON_JSON_BODY = "<non-json body>";
    private static final String RAW_NON_JSON = "not-json-content";
    private static final String PASSWORD_CHANGE_JSON = "{\"username\":\"Ada.Smith\",\"oldPassword\":\"a\",\"newPassword\":\"b\"}";
    private static final String CHAIN_FAILURE_MESSAGE = "Chain failure";

    private final RestTransactionFilter filter = new RestTransactionFilter();

    @Test
    void filtersOnlyApiPaths() {
        MockHttpServletRequest apiRequest = new MockHttpServletRequest(METHOD_GET, TRAINEES_PATH);
        MockHttpServletRequest staticRequest = new MockHttpServletRequest(METHOD_GET, HEALTH_PATH);

        assertFalse(filter.shouldNotFilter(apiRequest));
        assertTrue(filter.shouldNotFilter(staticRequest));
    }

    @Test
    void generatesTransactionIdSetsHeadersAndClearsMdc() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(METHOD_GET, TRAINEES_PATH);
        request.setQueryString(QUERY_STRING);
        request.setParameter(USERNAME_PARAM, USERNAME);
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> mdcInsideChain = new AtomicReference<>();

        FilterChain chain = (req, res) -> mdcInsideChain.set(MDC.get(RestTransactionFilter.TRANSACTION_ID));

        filter.doFilter(request, response, chain);

        String headerId = response.getHeader(RestTransactionFilter.TRANSACTION_HEADER);
        assertNotNull(headerId);
        assertEquals(headerId, mdcInsideChain.get());
        assertNull(MDC.get(RestTransactionFilter.TRANSACTION_ID));
    }

    @Test
    void propagatesIncomingTransactionIdAndGeneratesWhenBlank() throws Exception {
        MockHttpServletRequest validRequest = new MockHttpServletRequest(METHOD_GET, TRAINING_TYPES_PATH);
        validRequest.addHeader(RestTransactionFilter.TRANSACTION_HEADER, PADDED_TRANSACTION_ID);
        MockHttpServletResponse validResponse = new MockHttpServletResponse();

        filter.doFilter(validRequest, validResponse, (req, res) -> {
        });

        assertEquals(INCOMING_TRANSACTION_ID, validResponse.getHeader(RestTransactionFilter.TRANSACTION_HEADER));

        MockHttpServletRequest blankRequest = new MockHttpServletRequest(METHOD_GET, TRAINING_TYPES_PATH);
        blankRequest.addHeader(RestTransactionFilter.TRANSACTION_HEADER, BLANK_TRANSACTION_ID);
        MockHttpServletResponse blankResponse = new MockHttpServletResponse();

        filter.doFilter(blankRequest, blankResponse, (req, res) -> {
        });

        String generatedId = blankResponse.getHeader(RestTransactionFilter.TRANSACTION_HEADER);
        assertNotNull(generatedId);
        assertFalse(generatedId.isBlank());
    }

    @Test
    void masksSensitiveFieldsInJsonBodyAndHandlesNonJsonSafely() {
        String masked = RestTransactionFilter.maskSensitiveFields(SENSITIVE_JSON);

        assertTrue(masked.contains(EXPECTED_USERNAME_FIELD));
        assertTrue(masked.contains(EXPECTED_MASKED_OLD_PASSWORD));
        assertTrue(masked.contains(EXPECTED_MASKED_NEW_PASSWORD));
        assertTrue(masked.contains(EXPECTED_MASKED_PASSWORD));
        assertFalse(masked.contains(OLD_PASSWORD_VALUE));
        assertFalse(masked.contains(NEW_PASSWORD_VALUE));
        assertFalse(masked.contains(SECRET_VALUE));

        assertEquals(NON_JSON_BODY, RestTransactionFilter.maskSensitiveFields(RAW_NON_JSON));
    }

    @Test
    void clearsMdcAndRethrowsExceptionFromChain() {
        MockHttpServletRequest request = new MockHttpServletRequest(METHOD_POST, PASSWORD_PATH);
        request.setContent(PASSWORD_CHANGE_JSON.getBytes(StandardCharsets.UTF_8));
        MockHttpServletResponse response = new MockHttpServletResponse();

        FilterChain failingChain = (req, res) -> {
            req.getInputStream().readAllBytes();
            throw new ServletException(CHAIN_FAILURE_MESSAGE);
        };

        assertThrows(ServletException.class, () -> filter.doFilter(request, response, failingChain));
        assertNull(MDC.get(RestTransactionFilter.TRANSACTION_ID));
    }
}
