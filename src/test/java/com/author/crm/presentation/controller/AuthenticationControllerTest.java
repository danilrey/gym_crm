package com.author.crm.presentation.controller;

import com.author.crm.application.facade.Facade;
import com.author.crm.domain.exception.AuthenticationException;
import com.author.crm.domain.model.Credentials;
import com.author.crm.presentation.advice.RestExceptionHandler;
import com.author.crm.presentation.config.RestWebConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuthenticationControllerTest {
    private static final JsonMapper JSON = JsonMapper.shared();
    private static final String USERNAME = "Ada.Smith";
    private static final String PASSWORD = "secretPassword";
    private static final String NEW_PASSWORD = "newSecretPassword";
    private static final String LOGIN_PATH = "/api/auth/login";
    private static final String PASSWORD_PATH = "/api/auth/password";
    private static final String INVALID_CREDENTIALS_MESSAGE = "Invalid credentials";
    private static final String PASSWORD_CHANGE_BODY_TEMPLATE = """
            {"username":"%s","oldPassword":"%s","newPassword":"%s"}
            """;
    private static final String INVALID_PASSWORD_CHANGE_BODY = "{\"username\":\"Ada.Smith\",\"oldPassword\":\"\"}";
    private static final String FIELD_ERRORS = "errors";
    private static final int MIN_VALIDATION_ERROR_COUNT = 2;
    private static final String BASIC_PREFIX = "Basic ";
    private static final String CREDENTIALS_SEPARATOR = ":";

    @Mock
    private Facade facade;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = RestWebConfiguration.createValidator();
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthenticationController(facade))
                .setCustomArgumentResolvers(new RestWebConfiguration.BasicCredentialsResolver())
                .setControllerAdvice(new RestExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void loginReturnsOkForValidBasicCredentials() throws Exception {
        mockMvc.perform(get(LOGIN_PATH)
                        .header(HttpHeaders.AUTHORIZATION, basicHeader()))
                .andExpect(status().isOk());

        verify(facade).login(USERNAME, PASSWORD);
    }

    @Test
    void loginReturnsUnauthorizedWhenHeaderMissing() throws Exception {
        mockMvc.perform(get(LOGIN_PATH))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(facade);
    }

    @Test
    void loginReturnsUnauthorizedWhenFacadeRejectsCredentials() throws Exception {
        doThrow(new AuthenticationException(INVALID_CREDENTIALS_MESSAGE)).when(facade).login(USERNAME, PASSWORD);

        mockMvc.perform(get(LOGIN_PATH)
                        .header(HttpHeaders.AUTHORIZATION, basicHeader()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void changePasswordReturnsOkAndDelegatesToFacade() throws Exception {
        String payload = PASSWORD_CHANGE_BODY_TEMPLATE.formatted(USERNAME, PASSWORD, NEW_PASSWORD);

        mockMvc.perform(put(PASSWORD_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk());

        verify(facade).changePassword(new Credentials(USERNAME, PASSWORD), NEW_PASSWORD);
    }

    @Test
    void changePasswordReturnsBadRequestWhenPayloadInvalid() throws Exception {
        MvcResult result = mockMvc.perform(put(PASSWORD_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(INVALID_PASSWORD_CHANGE_BODY))
                .andExpect(status().isBadRequest())
                .andReturn();

        JsonNode body = JSON.readTree(result.getResponse().getContentAsString());
        assertTrue(body.path(FIELD_ERRORS).isArray());
        assertTrue(body.path(FIELD_ERRORS).size() >= MIN_VALIDATION_ERROR_COUNT);
        verifyNoInteractions(facade);
    }

    private static String basicHeader() {
        String token = Base64.getEncoder()
                .encodeToString((AuthenticationControllerTest.USERNAME + CREDENTIALS_SEPARATOR + AuthenticationControllerTest.PASSWORD).getBytes(StandardCharsets.UTF_8));
        return BASIC_PREFIX + token;
    }
}
