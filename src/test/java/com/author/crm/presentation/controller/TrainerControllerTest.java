package com.author.crm.presentation.controller;

import com.author.crm.application.facade.Facade;
import com.author.crm.domain.exception.AccessDeniedException;
import com.author.crm.domain.model.Credentials;
import com.author.crm.domain.model.Trainee;
import com.author.crm.domain.model.Trainer;
import com.author.crm.domain.model.TrainerTrainingCriteria;
import com.author.crm.domain.model.Training;
import com.author.crm.domain.model.TrainingType;
import com.author.crm.domain.model.User;
import com.author.crm.presentation.advice.RestExceptionHandler;
import com.author.crm.presentation.config.RestWebConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
import java.time.LocalDate;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class TrainerControllerTest {
    private static final JsonMapper JSON = JsonMapper.shared();
    private static final String BASE_PATH = "/api/trainers";
    private static final String STATUS_PATH = BASE_PATH + "/status";
    private static final String TRAININGS_PATH = BASE_PATH + "/trainings";
    private static final long TRAINEE_ID = 1L;
    private static final int FIRST_INDEX = 0;
    private static final int TRAINING_DURATION = 45;
    private static final String USERNAME = "John.Coach";
    private static final String PASSWORD = "generatedPassword";
    private static final String FIRST_NAME = "John";
    private static final String LAST_NAME = "Coach";
    private static final String TRAINEE_USERNAME = "Ada.Smith";
    private static final String TRAINEE_FIRST_NAME = "Ada";
    private static final String TRAINEE_LAST_NAME = "Smith";
    private static final String TRAINEE_FULL_NAME = "Ada Smith";
    private static final long SPECIALIZATION_ID = 4L;
    private static final TrainingType SPECIALIZATION = TrainingType.STRENGTH;
    private static final String SPECIALIZATION_NAME = "Strength";
    private static final String TRAINING_NAME = "Strength Session";
    private static final LocalDate PERIOD_FROM_DATE = LocalDate.of(2026, 2, 1);
    private static final LocalDate PERIOD_TO_DATE = LocalDate.of(2026, 2, 28);
    private static final LocalDate TRAINING_DATE = LocalDate.of(2026, 2, 10);
    private static final String PERIOD_FROM = "2026-02-01";
    private static final String PERIOD_TO = "2026-02-28";
    private static final String TRAINER_ROLE_REQUIRED_MESSAGE = "Trainer role required";
    private static final String PARAM_USERNAME = "username";
    private static final String PARAM_PERIOD_FROM = "periodFrom";
    private static final String PARAM_PERIOD_TO = "periodTo";
    private static final String PARAM_TRAINEE_NAME = "traineeName";
    private static final String FIELD_USERNAME = "username";
    private static final String FIELD_PASSWORD = "password";
    private static final String FIELD_FIRST_NAME = "firstName";
    private static final String FIELD_SPECIALIZATION = "specialization";
    private static final String FIELD_TRAINEES = "trainees";
    private static final String FIELD_TRAINEE_USERNAME = "traineeUsername";
    private static final String FIELD_TRAINING_NAME = "trainingName";
    private static final String FIELD_TRAINING_DURATION = "trainingDuration";
    private static final String FIELD_TRAINEE_NAME = "traineeName";
    private static final String FIELD_ERRORS = "errors";
    private static final String FIELD_DETAIL = "detail";
    private static final String REGISTER_BODY = "{\"firstName\":\"John\",\"lastName\":\"Coach\",\"specialization\":4}";
    private static final String INVALID_REGISTER_BODY = "{\"firstName\":\"John\",\"lastName\":\"Coach\"}";
    private static final String UPDATE_BODY = "{\"username\":\"John.Coach\",\"firstName\":\"John\",\"lastName\":\"Coach\",\"specialization\":999,\"isActive\":true}";
    private static final String DEACTIVATE_BODY = "{\"username\":\"John.Coach\",\"isActive\":false}";
    private static final String BASIC_PREFIX = "Basic ";
    private static final String CREDENTIALS_SEPARATOR = ":";
    private static final Credentials CREDENTIALS = new Credentials(USERNAME, PASSWORD);

    @Mock
    private Facade facade;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = RestWebConfiguration.createValidator();
        mockMvc = MockMvcBuilders.standaloneSetup(new TrainerController(facade))
                .setCustomArgumentResolvers(new RestWebConfiguration.BasicCredentialsResolver())
                .setControllerAdvice(new RestExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void registerCreatesTrainerWithSpecializationId() throws Exception {
        when(facade.createTrainer(any(Trainer.class), eq(SPECIALIZATION_ID))).thenReturn(trainer());

        MvcResult result = mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REGISTER_BODY))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode body = json(result);
        assertEquals(USERNAME, body.path(FIELD_USERNAME).asString());
        assertEquals(PASSWORD, body.path(FIELD_PASSWORD).asString());

        ArgumentCaptor<Trainer> captor = ArgumentCaptor.forClass(Trainer.class);
        verify(facade).createTrainer(captor.capture(), eq(SPECIALIZATION_ID));
        assertEquals(FIRST_NAME, captor.getValue().getUser().getFirstName());
        assertNull(captor.getValue().getSpecialization());
    }

    @Test
    void registerRejectsMissingSpecialization() throws Exception {
        MvcResult result = mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(INVALID_REGISTER_BODY))
                .andExpect(status().isBadRequest())
                .andReturn();

        assertTrue(json(result).path(FIELD_ERRORS).isArray());
        verifyNoInteractions(facade);
    }

    @Test
    void profileReturnsTrainerDetailsWithTrainees() throws Exception {
        Trainer profile = trainer();
        profile.setTrainees(List.of(trainee()));
        when(facade.selectTrainerProfile(CREDENTIALS)).thenReturn(profile);

        MvcResult result = mockMvc.perform(get(BASE_PATH)
                        .param(PARAM_USERNAME, USERNAME)
                        .header(HttpHeaders.AUTHORIZATION, basicHeader()))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode body = json(result);
        assertEquals(FIRST_NAME, body.path(FIELD_FIRST_NAME).asString());
        assertEquals(SPECIALIZATION_NAME, body.path(FIELD_SPECIALIZATION).asString());
        assertEquals(TRAINEE_USERNAME, body.path(FIELD_TRAINEES).get(FIRST_INDEX).path(FIELD_TRAINEE_USERNAME).asString());

        verify(facade).requireOwner(CREDENTIALS, USERNAME);
    }

    @Test
    void updateLeavesReadOnlySpecializationForServiceToPreserve() throws Exception {
        when(facade.updateTrainer(eq(CREDENTIALS), any(Trainer.class))).thenReturn(trainer());

        MvcResult result = mockMvc.perform(put(BASE_PATH)
                        .header(HttpHeaders.AUTHORIZATION, basicHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(UPDATE_BODY))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode body = json(result);
        assertEquals(USERNAME, body.path(FIELD_USERNAME).asString());
        assertEquals(SPECIALIZATION_NAME, body.path(FIELD_SPECIALIZATION).asString());

        ArgumentCaptor<Trainer> captor = ArgumentCaptor.forClass(Trainer.class);
        verify(facade).updateTrainer(eq(CREDENTIALS), captor.capture());
        assertNull(captor.getValue().getSpecialization());
        assertTrue(captor.getValue().getUser().isActive());
    }

    @Test
    void changeStatusUpdatesTrainerActiveFlag() throws Exception {
        mockMvc.perform(patch(STATUS_PATH)
                        .header(HttpHeaders.AUTHORIZATION, basicHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(DEACTIVATE_BODY))
                .andExpect(status().isOk());

        verify(facade).requireOwner(CREDENTIALS, USERNAME);
        verify(facade).activateDeactivateTrainer(CREDENTIALS, false);
    }

    @Test
    void trainingsReturnsFilteredTrainerTrainings() throws Exception {
        Training training = new Training(trainee(), trainer(), TRAINING_NAME,
                SPECIALIZATION, TRAINING_DATE, TRAINING_DURATION);
        when(facade.getTrainerTrainings(CREDENTIALS,
                new TrainerTrainingCriteria(PERIOD_FROM_DATE, PERIOD_TO_DATE, TRAINEE_FIRST_NAME)))
                .thenReturn(List.of(training));

        MvcResult result = mockMvc.perform(get(TRAININGS_PATH)
                        .param(PARAM_USERNAME, USERNAME)
                        .param(PARAM_PERIOD_FROM, PERIOD_FROM)
                        .param(PARAM_PERIOD_TO, PERIOD_TO)
                        .param(PARAM_TRAINEE_NAME, TRAINEE_FIRST_NAME)
                        .header(HttpHeaders.AUTHORIZATION, basicHeader()))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode first = json(result).get(FIRST_INDEX);
        assertEquals(TRAINING_NAME, first.path(FIELD_TRAINING_NAME).asString());
        assertEquals(TRAINING_DURATION, first.path(FIELD_TRAINING_DURATION).asInt());
        assertEquals(TRAINEE_FULL_NAME, first.path(FIELD_TRAINEE_NAME).asString());

        verify(facade).requireOwner(CREDENTIALS, USERNAME);
    }

    @Test
    void profileReturnsForbiddenWhenTraineeAccessesTrainerEndpoint() throws Exception {
        doThrow(new AccessDeniedException(TRAINER_ROLE_REQUIRED_MESSAGE)).when(facade).selectTrainerProfile(CREDENTIALS);

        MvcResult result = mockMvc.perform(get(BASE_PATH)
                        .param(PARAM_USERNAME, USERNAME)
                        .header(HttpHeaders.AUTHORIZATION, basicHeader()))
                .andExpect(status().isForbidden())
                .andReturn();

        assertEquals(TRAINER_ROLE_REQUIRED_MESSAGE, json(result).path(FIELD_DETAIL).asString());
    }

    private static JsonNode json(MvcResult result) throws Exception {
        return JSON.readTree(result.getResponse().getContentAsString());
    }

    private static Trainer trainer() {
        User user = new User(FIRST_NAME, LAST_NAME, USERNAME, PASSWORD, true);
        return new Trainer(user, SPECIALIZATION);
    }

    private static Trainee trainee() {
        return new Trainee(TRAINEE_ID, TRAINEE_FIRST_NAME, TRAINEE_LAST_NAME, TRAINEE_USERNAME, PASSWORD, true, null, null);
    }

    private static String basicHeader() {
        String token = Base64.getEncoder()
                .encodeToString((TrainerControllerTest.USERNAME + CREDENTIALS_SEPARATOR + TrainerControllerTest.PASSWORD).getBytes(StandardCharsets.UTF_8));
        return BASIC_PREFIX + token;
    }
}
