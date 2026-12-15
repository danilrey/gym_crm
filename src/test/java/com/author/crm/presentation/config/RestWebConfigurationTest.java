package com.author.crm.presentation.config;

import com.author.crm.domain.exception.AuthenticationException;
import com.author.crm.domain.model.Credentials;
import com.author.crm.infrastructure.config.AppConfig;
import com.author.crm.presentation.controller.AuthenticationController;
import com.author.crm.presentation.controller.TraineeController;
import com.author.crm.presentation.controller.TrainerController;
import com.author.crm.presentation.controller.TrainingController;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RestWebConfigurationTest {
    private static final String HANDLE_METHOD = "handle";
    private static final int CREDENTIALS_PARAM_INDEX = 0;
    private static final int OTHER_PARAM_INDEX = 1;
    private static final String CREDENTIALS_WITH_COLONS = "Ada.Smith:pass:with:colons";
    private static final String USERNAME_VALUE = "Ada.Smith";
    private static final String PASSWORD_WITH_COLONS = "pass:with:colons";
    private static final String LOWERCASE_BASIC_PREFIX = "basic ";
    private static final String BASIC_PREFIX = "Basic ";
    private static final String CREDENTIALS_SEPARATOR = ":";
    private static final String BEARER_HEADER = "Bearer token";
    private static final String MALFORMED_BASIC_HEADER = "Basic !!!not-base64!!!";
    private static final String NO_COLON_RAW = "no-colon-separator";
    private static final String MISSING_USERNAME_RAW = ":passwordOnly";
    private static final String BLANK_USERNAME_RAW = "   :password";
    private static final String BLANK_PASSWORD_RAW = "Ada.Smith:   ";
    private static final String TRAINEES_PATH = "/api/trainees";
    private static final String TRAINERS_PATH = "/api/trainers";
    private static final String TRAININGS_PATH = "/api/trainings";
    private static final String TRAINEE_TRAININGS_PATH = "/api/trainees/trainings";
    private static final String TRAINER_TRAININGS_PATH = "/api/trainers/trainings";
    private static final String TRAINEE_STATUS_PATH = "/api/trainees/status";
    private static final String TRAINEE_TRAINERS_PATH = "/api/trainees/trainers";
    private static final String TRAINEE_REGISTRATION_BODY = "{\"firstName\":\"Ada\",\"lastName\":\"Smith\",\"dateOfBirth\":\"2000-01-01\",\"address\":\"Park Avenue\"}";
    private static final String INVALID_REGISTRATION_BODY = "{\"firstName\":\"Ada\"}";
    private static final String TRAINER_REGISTRATION_BODY = "{\"firstName\":\"John\",\"lastName\":\"Coach\",\"specialization\":1}";
    private static final String ADD_TRAINING_BODY_TEMPLATE = "{\"traineeUsername\":\"%s\",\"trainerUsername\":\"%s\",\"trainingName\":\"Cardio\",\"trainingDate\":\"2026-06-15\",\"trainingDuration\":45}";
    private static final String STATUS_UPDATE_BODY_TEMPLATE = "{\"username\":\"%s\",\"isActive\":false}";
    private static final String REPLACE_TRAINERS_BODY_TEMPLATE = "{\"traineeUsername\":\"%s\",\"trainers\":[{\"trainerUsername\":\"%s\"}]}";
    private static final String USERNAME_JSON_FRAGMENT = "\"username\":";
    private static final String PASSWORD_JSON_FRAGMENT = "\"password\":";
    private static final String ERRORS_JSON_FRAGMENT = "\"errors\":";
    private static final String FIELD_USERNAME = "username";
    private static final String FIELD_PASSWORD = "password";
    private static final String PARAM_PERIOD_FROM = "periodFrom";
    private static final String PARAM_PERIOD_TO = "periodTo";
    private static final String PARAM_TRAINER_NAME = "trainerName";
    private static final String PARAM_TRAINEE_NAME = "traineeName";
    private static final String PARAM_TRAINING_TYPE = "trainingType";
    private static final String PERIOD_FROM = "2026-06-01";
    private static final String PERIOD_TO = "2026-06-30";
    private static final String TRAINER_FIRST_NAME = "John";
    private static final String TRAINEE_FIRST_NAME = "Ada";
    private static final String TRAINING_TYPE_FITNESS = "Fitness";
    private static final int EXPECTED_SINGLE_RESULT = 1;

    private final RestWebConfiguration.BasicCredentialsResolver resolver = new RestWebConfiguration.BasicCredentialsResolver();

    @Test
    void supportsOnlyCredentialsParameterType() throws Exception {
        Method method = SampleHandler.class.getDeclaredMethod(HANDLE_METHOD, Credentials.class, String.class);

        assertTrue(resolver.supportsParameter(new MethodParameter(method, CREDENTIALS_PARAM_INDEX)));
        assertFalse(resolver.supportsParameter(new MethodParameter(method, OTHER_PARAM_INDEX)));
    }

    @Test
    void resolvesValidBasicHeaderIncludingColonsInPassword() {
        String encoded = Base64.getEncoder().encodeToString(CREDENTIALS_WITH_COLONS.getBytes(StandardCharsets.UTF_8));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.AUTHORIZATION, LOWERCASE_BASIC_PREFIX + encoded);

        Credentials resolved = resolver.resolveArgument(null, null, new ServletWebRequest(request), null);

        assertEquals(USERNAME_VALUE, resolved.username());
        assertEquals(PASSWORD_WITH_COLONS, resolved.password());
    }

    @Test
    void rejectsMissingMalformedOrIncompleteBasicHeader() {
        assertThrows(AuthenticationException.class, () -> resolveHeader(null));
        assertThrows(AuthenticationException.class, () -> resolveHeader(BEARER_HEADER));
        assertThrows(AuthenticationException.class, () -> resolveHeader(MALFORMED_BASIC_HEADER));
        assertThrows(AuthenticationException.class, () -> resolveRaw(NO_COLON_RAW));
        assertThrows(AuthenticationException.class, () -> resolveRaw(MISSING_USERNAME_RAW));
        assertThrows(AuthenticationException.class, () -> resolveRaw(BLANK_USERNAME_RAW));
        assertThrows(AuthenticationException.class, () -> resolveRaw(BLANK_PASSWORD_RAW));
    }

    @Test
    void plainSpringMvcConfigurationCreatesRestControllersAndValidatesRequests() throws Exception {
        try (AnnotationConfigWebApplicationContext context = new AnnotationConfigWebApplicationContext()) {
            context.setServletContext(new MockServletContext());
            context.register(AppConfig.class, RestWebConfiguration.class);
            context.refresh();

            assertNotNull(context.getBean(AuthenticationController.class));
            assertNotNull(context.getBean(TraineeController.class));
            assertNotNull(context.getBean(TrainerController.class));
            assertNotNull(context.getBean(TrainingController.class));

            MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).build();
            MvcResult registration = mvc.perform(post(TRAINEES_PATH)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(TRAINEE_REGISTRATION_BODY))
                    .andExpect(status().isOk())
                    .andReturn();
            assertTrue(registration.getResponse().getContentAsString().contains(USERNAME_JSON_FRAGMENT));
            assertTrue(registration.getResponse().getContentAsString().contains(PASSWORD_JSON_FRAGMENT));

            MvcResult invalidRegistration = mvc.perform(post(TRAINEES_PATH)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(INVALID_REGISTRATION_BODY))
                    .andExpect(status().isBadRequest())
                    .andReturn();
            assertTrue(invalidRegistration.getResponse().getContentAsString().contains(ERRORS_JSON_FRAGMENT));

            JsonMapper json = JsonMapper.shared();
            JsonNode traineeCreds = json.readTree(registration.getResponse().getContentAsString());
            String traineeUsername = traineeCreds.path(FIELD_USERNAME).asString();
            String traineeAuth = basic(traineeUsername, traineeCreds.path(FIELD_PASSWORD).asString());

            MvcResult trainerReg = mvc.perform(post(TRAINERS_PATH)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(TRAINER_REGISTRATION_BODY))
                    .andExpect(status().isOk())
                    .andReturn();
            JsonNode trainerCreds = json.readTree(trainerReg.getResponse().getContentAsString());
            String trainerUsername = trainerCreds.path(FIELD_USERNAME).asString();
            String trainerAuth = basic(trainerUsername, trainerCreds.path(FIELD_PASSWORD).asString());

            mvc.perform(post(TRAININGS_PATH)
                            .header(HttpHeaders.AUTHORIZATION, trainerAuth)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(ADD_TRAINING_BODY_TEMPLATE.formatted(traineeUsername, trainerUsername)))
                    .andExpect(status().isOk());

            MvcResult traineeTrainings = mvc.perform(get(TRAINEE_TRAININGS_PATH)
                            .param(FIELD_USERNAME, traineeUsername)
                            .param(PARAM_PERIOD_FROM, PERIOD_FROM)
                            .param(PARAM_PERIOD_TO, PERIOD_TO)
                            .param(PARAM_TRAINER_NAME, TRAINER_FIRST_NAME)
                            .param(PARAM_TRAINING_TYPE, TRAINING_TYPE_FITNESS)
                            .header(HttpHeaders.AUTHORIZATION, traineeAuth))
                    .andExpect(status().isOk())
                    .andReturn();
            assertEquals(EXPECTED_SINGLE_RESULT, json.readTree(traineeTrainings.getResponse().getContentAsString()).size());

            MvcResult trainerTrainings = mvc.perform(get(TRAINER_TRAININGS_PATH)
                            .param(FIELD_USERNAME, trainerUsername)
                            .param(PARAM_TRAINEE_NAME, TRAINEE_FIRST_NAME)
                            .header(HttpHeaders.AUTHORIZATION, trainerAuth))
                    .andExpect(status().isOk())
                    .andReturn();
            assertEquals(EXPECTED_SINGLE_RESULT, json.readTree(trainerTrainings.getResponse().getContentAsString()).size());

            mvc.perform(patch(TRAINEE_STATUS_PATH)
                            .header(HttpHeaders.AUTHORIZATION, traineeAuth)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(STATUS_UPDATE_BODY_TEMPLATE.formatted(traineeUsername)))
                    .andExpect(status().isOk());

            MvcResult replacedTrainers = mvc.perform(put(TRAINEE_TRAINERS_PATH)
                            .header(HttpHeaders.AUTHORIZATION, traineeAuth)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(REPLACE_TRAINERS_BODY_TEMPLATE.formatted(traineeUsername, trainerUsername)))
                    .andExpect(status().isOk())
                    .andReturn();
            assertEquals(EXPECTED_SINGLE_RESULT, json.readTree(replacedTrainers.getResponse().getContentAsString()).size());

            mvc.perform(delete(TRAINEES_PATH)
                            .param(FIELD_USERNAME, traineeUsername)
                            .header(HttpHeaders.AUTHORIZATION, traineeAuth))
                    .andExpect(status().isOk());
        }
    }

    private static String basic(String username, String password) {
        return BASIC_PREFIX + Base64.getEncoder()
                .encodeToString((username + CREDENTIALS_SEPARATOR + password).getBytes(StandardCharsets.UTF_8));
    }

    private void resolveRaw(String raw) {
        String encoded = Base64.getEncoder().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
        resolveHeader(BASIC_PREFIX + encoded);
    }

    private void resolveHeader(String header) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (header != null) {
            request.addHeader(HttpHeaders.AUTHORIZATION, header);
        }
        resolver.resolveArgument(null, null, new ServletWebRequest(request), null);
    }

    static class SampleHandler {
        void handle(Credentials credentials, String other) {
        }
    }
}
