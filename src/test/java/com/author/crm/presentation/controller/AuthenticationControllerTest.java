package com.author.crm.presentation.controller;

import com.author.crm.application.facade.Facade;
import com.author.crm.domain.exception.AccessDeniedException;
import com.author.crm.domain.exception.AccountLockedException;
import com.author.crm.domain.exception.AuthenticationException;
import com.author.crm.domain.model.Credentials;
import com.author.crm.presentation.advice.RestExceptionHandler;
import com.author.crm.presentation.config.RestWebConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.security.Principal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuthenticationControllerTest {
    private static final JsonMapper JSON = JsonMapper.shared();
    private static final String USERNAME = "Ada.Smith";
    private static final String OTHER_USERNAME = "Bob.Jones";
    private static final String PASSWORD = "secretPassword";
    private static final String NEW_PASSWORD = "newSecretPassword";
    private static final String JWT_TOKEN = "jwt.token.value";
    private static final String TOKEN_TYPE_BEARER = "Bearer";
    private static final String LOGIN_PATH = "/api/auth/login";
    private static final String PASSWORD_PATH = "/api/auth/password";
    private static final String INVALID_CREDENTIALS_MESSAGE = "Invalid credentials";
    private static final String LOCKED_MESSAGE = "Account locked";
    private static final String FORBIDDEN_MESSAGE = "Forbidden";
    private static final String LOGIN_BODY_TEMPLATE = "{\"username\":\"%s\",\"password\":\"%s\"}";
    private static final String INVALID_LOGIN_BODY = "{\"username\":\"\",\"password\":\"\"}";
    private static final String PASSWORD_CHANGE_BODY_TEMPLATE = """
            {"username":"%s","oldPassword":"%s","newPassword":"%s"}
            """;
    private static final String INVALID_PASSWORD_CHANGE_BODY = "{\"username\":\"Ada.Smith\",\"oldPassword\":\"\"}";
    private static final String FIELD_TOKEN = "token";
    private static final String FIELD_TOKEN_TYPE = "tokenType";
    private static final String FIELD_ERRORS = "errors";
    private static final int MIN_VALIDATION_ERROR_COUNT = 2;

    @Mock
    private Facade facade;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = RestWebConfiguration.createValidator();
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthenticationController(facade))
                .setControllerAdvice(new RestExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void loginReturnsJwtTokenInBody() throws Exception {
        when(facade.login(USERNAME, PASSWORD)).thenReturn(JWT_TOKEN);
        String payload = LOGIN_BODY_TEMPLATE.formatted(USERNAME, PASSWORD);

        MvcResult result = mockMvc.perform(post(LOGIN_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode body = JSON.readTree(result.getResponse().getContentAsString());
        assertEquals(JWT_TOKEN, body.path(FIELD_TOKEN).asString());
        assertEquals(TOKEN_TYPE_BEARER, body.path(FIELD_TOKEN_TYPE).asString());
        verify(facade).login(USERNAME, PASSWORD);
    }

    @Test
    void loginReturnsBadRequestWhenPayloadInvalid() throws Exception {
        MvcResult result = mockMvc.perform(post(LOGIN_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(INVALID_LOGIN_BODY))
                .andExpect(status().isBadRequest())
                .andReturn();

        JsonNode body = JSON.readTree(result.getResponse().getContentAsString());
        assertTrue(body.path(FIELD_ERRORS).isArray());
        assertTrue(body.path(FIELD_ERRORS).size() >= MIN_VALIDATION_ERROR_COUNT);
        verifyNoInteractions(facade);
    }

    @Test
    void loginReturnsUnauthorizedWhenFacadeRejectsCredentials() throws Exception {
        when(facade.login(USERNAME, PASSWORD)).thenThrow(new AuthenticationException(INVALID_CREDENTIALS_MESSAGE));
        String payload = LOGIN_BODY_TEMPLATE.formatted(USERNAME, PASSWORD);

        mockMvc.perform(post(LOGIN_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginReturnsTooManyRequestsWhenAccountIsLocked() throws Exception {
        when(facade.login(USERNAME, PASSWORD)).thenThrow(new AccountLockedException(LOCKED_MESSAGE));
        String payload = LOGIN_BODY_TEMPLATE.formatted(USERNAME, PASSWORD);

        mockMvc.perform(post(LOGIN_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void changePasswordReturnsOkAndDelegatesToFacade() throws Exception {
        String payload = PASSWORD_CHANGE_BODY_TEMPLATE.formatted(USERNAME, PASSWORD, NEW_PASSWORD);

        mockMvc.perform(put(PASSWORD_PATH)
                        .principal(principal())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk());

        verify(facade).requireOwner(USERNAME, USERNAME);
        verify(facade).changePassword(new Credentials(USERNAME, PASSWORD), NEW_PASSWORD);
    }

    @Test
    void changePasswordReturnsForbiddenWhenUsernameDoesNotMatchPrincipal() throws Exception {
        doThrow(new AccessDeniedException(FORBIDDEN_MESSAGE)).when(facade).requireOwner(USERNAME, OTHER_USERNAME);
        String payload = PASSWORD_CHANGE_BODY_TEMPLATE.formatted(OTHER_USERNAME, PASSWORD, NEW_PASSWORD);

        mockMvc.perform(put(PASSWORD_PATH)
                        .principal(principal())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isForbidden());
    }

    @Test
    void changePasswordReturnsBadRequestWhenPayloadInvalid() throws Exception {
        MvcResult result = mockMvc.perform(put(PASSWORD_PATH)
                        .principal(principal())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(INVALID_PASSWORD_CHANGE_BODY))
                .andExpect(status().isBadRequest())
                .andReturn();

        JsonNode body = JSON.readTree(result.getResponse().getContentAsString());
        assertTrue(body.path(FIELD_ERRORS).isArray());
        assertTrue(body.path(FIELD_ERRORS).size() >= MIN_VALIDATION_ERROR_COUNT);
        verifyNoInteractions(facade);
    }

    private static Principal principal() {
        return () -> AuthenticationControllerTest.USERNAME;
    }
}
