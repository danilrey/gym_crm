package com.author.crm.presentation.controller;

import com.author.crm.application.facade.Facade;
import com.author.crm.domain.exception.AccessDeniedException;
import com.author.crm.domain.exception.ActiveStatusConflictException;
import com.author.crm.domain.model.Trainee;
import com.author.crm.domain.model.TraineeTrainingCriteria;
import com.author.crm.domain.model.Trainer;
import com.author.crm.domain.model.Training;
import com.author.crm.domain.model.TrainingType;
import com.author.crm.domain.model.User;
import com.author.crm.domain.model.UserRole;
import com.author.crm.presentation.advice.RestExceptionHandler;
import com.author.crm.presentation.config.RestWebConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class TraineeControllerTest {
    private static final JsonMapper JSON = JsonMapper.shared();
    private static final String BASE_PATH = "/api/trainees";
    private static final String STATUS_PATH = BASE_PATH + "/status";
    private static final String UNASSIGNED_TRAINERS_PATH = BASE_PATH + "/trainers/unassigned";
    private static final String TRAINERS_PATH = BASE_PATH + "/trainers";
    private static final String TRAININGS_PATH = BASE_PATH + "/trainings";
    private static final long TRAINEE_ID = 1L;
    private static final int FIRST_INDEX = 0;
    private static final int TRAINING_DURATION = 60;
    private static final String USERNAME = "Ada.Smith";
    private static final String OTHER_USERNAME = "Bob.Jones";
    private static final String PASSWORD = "generatedPassword";
    private static final String JWT_TOKEN = "trainee.jwt.token";
    private static final String TOKEN_TYPE_BEARER = "Bearer";
    private static final String FIRST_NAME = "Ada";
    private static final String UPDATED_FIRST_NAME = "Updated";
    private static final String LAST_NAME = "Smith";
    private static final String ADDRESS = "Park Avenue";
    private static final LocalDate BIRTH_DATE = LocalDate.of(2000, 1, 1);
    private static final LocalDate PERIOD_FROM_DATE = LocalDate.of(2026, 1, 1);
    private static final LocalDate PERIOD_TO_DATE = LocalDate.of(2026, 1, 31);
    private static final LocalDate TRAINING_DATE = LocalDate.of(2026, 1, 15);
    private static final String PERIOD_FROM = "2026-01-01";
    private static final String PERIOD_TO = "2026-01-31";
    private static final String TRAINER_USERNAME = "John.Coach";
    private static final String TRAINER_FIRST_NAME = "John";
    private static final String TRAINER_LAST_NAME = "Coach";
    private static final String TRAINER_FULL_NAME = "John Coach";
    private static final TrainingType SPECIALIZATION = TrainingType.YOGA;
    private static final String SPECIALIZATION_NAME = "Yoga";
    private static final String UNKNOWN_TRAINING_TYPE = "Boxing";
    private static final String TRAINING_NAME = "Morning Yoga";
    private static final String FORBIDDEN_MESSAGE = "Forbidden";
    private static final String ALREADY_INACTIVE_MESSAGE = "Already inactive";
    private static final String BLANK_VALUE = " ";
    private static final String PARAM_USERNAME = "username";
    private static final String PARAM_PERIOD_FROM = "periodFrom";
    private static final String PARAM_PERIOD_TO = "periodTo";
    private static final String PARAM_TRAINER_NAME = "trainerName";
    private static final String PARAM_TRAINING_TYPE = "trainingType";
    private static final String FIELD_USERNAME = "username";
    private static final String FIELD_PASSWORD = "password";
    private static final String FIELD_TOKEN = "token";
    private static final String FIELD_TOKEN_TYPE = "tokenType";
    private static final String FIELD_FIRST_NAME = "firstName";
    private static final String FIELD_LAST_NAME = "lastName";
    private static final String FIELD_ADDRESS = "address";
    private static final String FIELD_IS_ACTIVE = "isActive";
    private static final String FIELD_TRAINERS = "trainers";
    private static final String FIELD_TRAINER_USERNAME = "trainerUsername";
    private static final String FIELD_TRAINER_SPECIALIZATION = "trainerSpecialization";
    private static final String FIELD_TRAINING_NAME = "trainingName";
    private static final String FIELD_TRAINING_DURATION = "trainingDuration";
    private static final String FIELD_TRAINER_NAME = "trainerName";
    private static final String FIELD_ERRORS = "errors";
    private static final String FIELD_DETAIL = "detail";
    private static final String REGISTER_BODY = "{\"firstName\":\"Ada\",\"lastName\":\"Smith\",\"dateOfBirth\":\"2000-01-01\",\"address\":\"Park Avenue\"}";
    private static final String INVALID_REGISTER_BODY = "{\"firstName\":\"Ada:Bad\"}";
    private static final String UPDATE_BODY = "{\"username\":\"Ada.Smith\",\"firstName\":\"Updated\",\"lastName\":\"Smith\",\"dateOfBirth\":\"2000-01-01\",\"address\":\"Park Avenue\",\"isActive\":false}";
    private static final String DEACTIVATE_BODY = "{\"username\":\"Ada.Smith\",\"isActive\":false}";
    private static final String REPLACE_TRAINERS_BODY = "{\"traineeUsername\":\"Ada.Smith\",\"trainers\":[{\"trainerUsername\":\"John.Coach\"}]}";

    @Mock
    private Facade facade;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = RestWebConfiguration.createValidator();
        mockMvc = MockMvcBuilders.standaloneSetup(new TraineeController(facade))
                .setControllerAdvice(new RestExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void registerCreatesTraineeAndReturnsCredentialsWithJwtToken() throws Exception {
        Trainee created = new Trainee(TRAINEE_ID, FIRST_NAME, LAST_NAME, USERNAME, PASSWORD, true, BIRTH_DATE, ADDRESS);
        when(facade.createTrainee(any(Trainee.class))).thenReturn(created);
        when(facade.issueToken(USERNAME, UserRole.TRAINEE)).thenReturn(JWT_TOKEN);

        MvcResult result = mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REGISTER_BODY))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode body = json(result);
        assertEquals(USERNAME, body.path(FIELD_USERNAME).asString());
        assertEquals(PASSWORD, body.path(FIELD_PASSWORD).asString());
        assertEquals(JWT_TOKEN, body.path(FIELD_TOKEN).asString());
        assertEquals(TOKEN_TYPE_BEARER, body.path(FIELD_TOKEN_TYPE).asString());

        ArgumentCaptor<Trainee> captor = ArgumentCaptor.forClass(Trainee.class);
        verify(facade).createTrainee(captor.capture());
        verify(facade).issueToken(USERNAME, UserRole.TRAINEE);
        assertEquals(FIRST_NAME, captor.getValue().getUser().getFirstName());
        assertEquals(LAST_NAME, captor.getValue().getUser().getLastName());
        assertEquals(BIRTH_DATE, captor.getValue().getDateOfBirth());
        assertEquals(ADDRESS, captor.getValue().getAddress());
        assertTrue(captor.getValue().getUser().isActive());
    }

    @Test
    void registerRejectsInvalidPayload() throws Exception {
        MvcResult result = mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(INVALID_REGISTER_BODY))
                .andExpect(status().isBadRequest())
                .andReturn();

        assertTrue(json(result).path(FIELD_ERRORS).isArray());
        verifyNoInteractions(facade);
    }

    @Test
    void profileReturnsTraineeDetailsWithTrainers() throws Exception {
        Trainee trainee = new Trainee(TRAINEE_ID, FIRST_NAME, LAST_NAME, USERNAME, PASSWORD, true, BIRTH_DATE, ADDRESS);
        trainee.setTrainers(Set.of(trainer()));
        when(facade.selectTraineeProfile(USERNAME)).thenReturn(trainee);

        MvcResult result = mockMvc.perform(get(BASE_PATH)
                        .param(PARAM_USERNAME, USERNAME)
                        .principal(principal()))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode body = json(result);
        assertEquals(FIRST_NAME, body.path(FIELD_FIRST_NAME).asString());
        assertEquals(LAST_NAME, body.path(FIELD_LAST_NAME).asString());
        assertEquals(ADDRESS, body.path(FIELD_ADDRESS).asString());
        assertTrue(body.path(FIELD_IS_ACTIVE).asBoolean());
        assertEquals(TRAINER_USERNAME, body.path(FIELD_TRAINERS).get(FIRST_INDEX).path(FIELD_TRAINER_USERNAME).asString());
        assertEquals(SPECIALIZATION_NAME, body.path(FIELD_TRAINERS).get(FIRST_INDEX).path(FIELD_TRAINER_SPECIALIZATION).asString());

        verify(facade).requireOwner(USERNAME, USERNAME);
        verify(facade).selectTraineeProfile(USERNAME);
    }

    @Test
    void profileReturnsForbiddenWhenOwnerCheckFails() throws Exception {
        doThrow(new AccessDeniedException(FORBIDDEN_MESSAGE)).when(facade).requireOwner(USERNAME, OTHER_USERNAME);

        MvcResult result = mockMvc.perform(get(BASE_PATH)
                        .param(PARAM_USERNAME, OTHER_USERNAME)
                        .principal(principal()))
                .andExpect(status().isForbidden())
                .andReturn();

        assertEquals(FORBIDDEN_MESSAGE, json(result).path(FIELD_DETAIL).asString());
    }

    @Test
    void profileReturnsBadRequestWhenUsernameParamIsBlank() throws Exception {
        MvcResult result = mockMvc.perform(get(BASE_PATH)
                        .param(PARAM_USERNAME, BLANK_VALUE)
                        .principal(principal()))
                .andExpect(status().isBadRequest())
                .andReturn();

        assertTrue(json(result).path(FIELD_ERRORS).isArray());
        verifyNoInteractions(facade);
    }

    @Test
    void updateUpdatesTraineeAndReturnsUpdatedProfile() throws Exception {
        Trainee updated = new Trainee(TRAINEE_ID, UPDATED_FIRST_NAME, LAST_NAME, USERNAME, PASSWORD, false, BIRTH_DATE, ADDRESS);
        when(facade.updateTrainee(eq(USERNAME), any(Trainee.class))).thenReturn(updated);

        MvcResult result = mockMvc.perform(put(BASE_PATH)
                        .principal(principal())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(UPDATE_BODY))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode body = json(result);
        assertEquals(USERNAME, body.path(FIELD_USERNAME).asString());
        assertEquals(UPDATED_FIRST_NAME, body.path(FIELD_FIRST_NAME).asString());
        assertFalse(body.path(FIELD_IS_ACTIVE).asBoolean());

        verify(facade).requireOwner(USERNAME, USERNAME);
        verify(facade).updateTrainee(eq(USERNAME), any(Trainee.class));
    }

    @Test
    void deleteRemovesTraineeProfile() throws Exception {
        mockMvc.perform(delete(BASE_PATH)
                        .param(PARAM_USERNAME, USERNAME)
                        .principal(principal()))
                .andExpect(status().isOk());

        verify(facade).requireOwner(USERNAME, USERNAME);
        verify(facade).deleteTrainee(USERNAME);
    }

    @Test
    void changeStatusUpdatesActiveFlagAndReturnsConflictWhenAlreadySet() throws Exception {
        mockMvc.perform(patch(STATUS_PATH)
                        .principal(principal())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(DEACTIVATE_BODY))
                .andExpect(status().isOk());

        verify(facade).activateDeactivateTrainee(USERNAME, false);

        doThrow(new ActiveStatusConflictException(ALREADY_INACTIVE_MESSAGE))
                .when(facade).activateDeactivateTrainee(USERNAME, false);

        MvcResult result = mockMvc.perform(patch(STATUS_PATH)
                        .principal(principal())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(DEACTIVATE_BODY))
                .andExpect(status().isConflict())
                .andReturn();

        assertEquals(ALREADY_INACTIVE_MESSAGE, json(result).path(FIELD_DETAIL).asString());
    }

    @Test
    void unassignedTrainersReturnsActiveTrainerSummaries() throws Exception {
        when(facade.getUnassignedTrainersForTrainee(USERNAME)).thenReturn(List.of(trainer()));

        MvcResult result = mockMvc.perform(get(UNASSIGNED_TRAINERS_PATH)
                        .param(PARAM_USERNAME, USERNAME)
                        .principal(principal()))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode first = json(result).get(FIRST_INDEX);
        assertEquals(TRAINER_USERNAME, first.path(FIELD_TRAINER_USERNAME).asString());
        assertEquals(SPECIALIZATION_NAME, first.path(FIELD_TRAINER_SPECIALIZATION).asString());

        verify(facade).requireOwner(USERNAME, USERNAME);
        verify(facade).getUnassignedTrainersForTrainee(USERNAME);
    }

    @Test
    void replaceTrainersUpdatesTraineeTrainersList() throws Exception {
        when(facade.updateTraineeTrainersList(USERNAME, List.of(TRAINER_USERNAME))).thenReturn(List.of(trainer()));

        MvcResult result = mockMvc.perform(put(TRAINERS_PATH)
                        .principal(principal())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REPLACE_TRAINERS_BODY))
                .andExpect(status().isOk())
                .andReturn();

        assertEquals(TRAINER_USERNAME, json(result).get(FIRST_INDEX).path(FIELD_TRAINER_USERNAME).asString());
        verify(facade).requireOwner(USERNAME, USERNAME);
        verify(facade).updateTraineeTrainersList(USERNAME, List.of(TRAINER_USERNAME));
    }

    @Test
    void trainingsReturnsFilteredTrainings() throws Exception {
        Training training = new Training(new Trainee(TRAINEE_ID), trainer(), TRAINING_NAME,
                SPECIALIZATION, TRAINING_DATE, TRAINING_DURATION);
        when(facade.getTraineeTrainings(USERNAME,
                new TraineeTrainingCriteria(PERIOD_FROM_DATE, PERIOD_TO_DATE, TRAINER_FIRST_NAME, SPECIALIZATION)))
                .thenReturn(List.of(training));

        MvcResult result = mockMvc.perform(get(TRAININGS_PATH)
                        .param(PARAM_USERNAME, USERNAME)
                        .param(PARAM_PERIOD_FROM, PERIOD_FROM)
                        .param(PARAM_PERIOD_TO, PERIOD_TO)
                        .param(PARAM_TRAINER_NAME, TRAINER_FIRST_NAME)
                        .param(PARAM_TRAINING_TYPE, SPECIALIZATION_NAME)
                        .principal(principal()))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode first = json(result).get(FIRST_INDEX);
        assertEquals(TRAINING_NAME, first.path(FIELD_TRAINING_NAME).asString());
        assertEquals(TRAINING_DURATION, first.path(FIELD_TRAINING_DURATION).asInt());
        assertEquals(TRAINER_FULL_NAME, first.path(FIELD_TRAINER_NAME).asString());

        verify(facade).requireOwner(USERNAME, USERNAME);
    }

    @Test
    void trainingsRejectsUnknownTrainingTypeWithBadRequest() throws Exception {
        mockMvc.perform(get(TRAININGS_PATH)
                        .param(PARAM_USERNAME, USERNAME)
                        .param(PARAM_TRAINING_TYPE, UNKNOWN_TRAINING_TYPE)
                        .principal(principal()))
                .andExpect(status().isBadRequest());
    }

    private static JsonNode json(MvcResult result) throws Exception {
        return JSON.readTree(result.getResponse().getContentAsString());
    }

    private static Trainer trainer() {
        User user = new User(TRAINER_FIRST_NAME, TRAINER_LAST_NAME, TRAINER_USERNAME, PASSWORD, true);
        return new Trainer(user, SPECIALIZATION);
    }

    private static Principal principal() {
        return () -> USERNAME;
    }
}
