package com.author.crm.presentation.controller;

import com.author.crm.application.facade.Facade;
import com.author.crm.domain.exception.AccessDeniedException;
import com.author.crm.domain.exception.ResourceNotFoundException;
import com.author.crm.domain.model.Training;
import com.author.crm.domain.model.TrainingType;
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
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class TrainingControllerTest {
    private static final JsonMapper JSON = JsonMapper.shared();
    private static final String TRAININGS_PATH = "/api/trainings";
    private static final String TYPES_PATH = "/api/training-types";
    private static final String TRAINEE_USERNAME = "Ada.Smith";
    private static final String TRAINER_USERNAME = "John.Coach";
    private static final String TRAINING_NAME = "Morning Yoga";
    private static final LocalDate TRAINING_DATE = LocalDate.of(2026, 6, 15);
    private static final int TRAINING_DURATION = 60;
    private static final int FIRST_INDEX = 0;
    private static final long TYPE_ID = 2L;
    private static final String TYPE_NAME = "Yoga";
    private static final String TRAINER_ROLE_REQUIRED_MESSAGE = "Trainer role required";
    private static final String CREATE_TRAINING_BODY = "{\"traineeUsername\":\"Ada.Smith\",\"trainerUsername\":\"John.Coach\",\"trainingName\":\"Morning Yoga\",\"trainingDate\":\"2026-06-15\",\"trainingDuration\":60}";
    private static final String FRACTIONAL_DURATION_BODY = "{\"traineeUsername\":\"Ada.Smith\",\"trainerUsername\":\"John.Coach\",\"trainingName\":\"Morning Yoga\",\"trainingDate\":\"2026-06-15\",\"trainingDuration\":15.5}";
    private static final String ZERO_DURATION_BODY = "{\"traineeUsername\":\"Ada.Smith\",\"trainerUsername\":\"John.Coach\",\"trainingName\":\"Morning Yoga\",\"trainingDate\":\"2026-06-15\",\"trainingDuration\":0}";
    private static final String FIELD_ERRORS = "errors";
    private static final String FIELD_DETAIL = "detail";
    private static final String FIELD_TRAINING_TYPE_ID = "trainingTypeId";
    private static final String FIELD_TRAINING_TYPE = "trainingType";

    @Mock
    private Facade facade;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = RestWebConfiguration.createValidator();
        mockMvc = MockMvcBuilders.standaloneSetup(new TrainingController(facade))
                .setControllerAdvice(new RestExceptionHandler())
                .setMessageConverters(RestWebConfiguration.createJsonConverter())
                .setValidator(validator)
                .build();
    }

    @Test
    void createAddsTrainingForAuthenticatedTrainer() throws Exception {
        mockMvc.perform(post(TRAININGS_PATH)
                        .principal(principal(TRAINER_USERNAME))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_TRAINING_BODY))
                .andExpect(status().isCreated());

        ArgumentCaptor<Training> captor = ArgumentCaptor.forClass(Training.class);
        verify(facade).addTraining(eq(TRAINER_USERNAME), captor.capture());
        assertEquals(TRAINEE_USERNAME, captor.getValue().getTrainee().getUser().getUsername());
        assertEquals(TRAINER_USERNAME, captor.getValue().getTrainer().getUser().getUsername());
        assertEquals(TRAINING_NAME, captor.getValue().getName());
        assertEquals(TRAINING_DATE, captor.getValue().getDate());
        assertEquals(TRAINING_DURATION, captor.getValue().getDuration());
        assertNull(captor.getValue().getType());
    }

    @Test
    void createRejectsFractionalOrNonPositiveDuration() throws Exception {
        mockMvc.perform(post(TRAININGS_PATH)
                        .principal(principal(TRAINER_USERNAME))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(FRACTIONAL_DURATION_BODY))
                .andExpect(status().isBadRequest());

        MvcResult zeroDuration = mockMvc.perform(post(TRAININGS_PATH)
                        .principal(principal(TRAINER_USERNAME))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ZERO_DURATION_BODY))
                .andExpect(status().isBadRequest())
                .andReturn();

        assertTrue(json(zeroDuration).path(FIELD_ERRORS).isArray());
        verifyNoInteractions(facade);
    }

    @Test
    void createReturnsForbiddenWhenAuthenticatedUserIsNotAuthorizedTrainer() throws Exception {
        doThrow(new AccessDeniedException(TRAINER_ROLE_REQUIRED_MESSAGE))
                .when(facade).addTraining(eq(TRAINEE_USERNAME), any(Training.class));

        MvcResult result = mockMvc.perform(post(TRAININGS_PATH)
                        .principal(principal(TRAINEE_USERNAME))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_TRAINING_BODY))
                .andExpect(status().isForbidden())
                .andReturn();

        assertEquals(TRAINER_ROLE_REQUIRED_MESSAGE, json(result).path(FIELD_DETAIL).asString());
    }

    @Test
    void trainingTypesReturnsCatalog() throws Exception {
        when(facade.getTrainingTypes()).thenReturn(Map.of(TrainingType.YOGA, TYPE_ID));

        MvcResult result = mockMvc.perform(get(TYPES_PATH)
                        .principal(principal(TRAINEE_USERNAME)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode first = json(result).get(FIRST_INDEX);
        assertEquals(TYPE_ID, first.path(FIELD_TRAINING_TYPE_ID).asLong());
        assertEquals(TYPE_NAME, first.path(FIELD_TRAINING_TYPE).asString());
        verify(facade).getTrainingTypes();
    }

    @Test
    void deleteRemovesTrainingForAuthenticatedTrainer() throws Exception {
        mockMvc.perform(delete(TRAININGS_PATH + "/42")
                        .principal(principal(TRAINER_USERNAME)))
                .andExpect(status().isOk());

        verify(facade).deleteTraining(TRAINER_USERNAME, 42L);
    }

    @Test
    void deleteRejectsNonPositiveTrainingId() throws Exception {
        mockMvc.perform(delete(TRAININGS_PATH + "/0")
                        .principal(principal(TRAINER_USERNAME)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(facade);
    }

    @Test
    void deleteReturnsNotFoundWhenTrainingDoesNotExist() throws Exception {
        doThrow(new ResourceNotFoundException("Training not found: 99"))
                .when(facade).deleteTraining(TRAINER_USERNAME, 99L);

        MvcResult result = mockMvc.perform(delete(TRAININGS_PATH + "/99")
                        .principal(principal(TRAINER_USERNAME)))
                .andExpect(status().isNotFound())
                .andReturn();

        assertEquals("Training not found: 99", json(result).path(FIELD_DETAIL).asString());
    }

    @Test
    void deleteReturnsForbiddenWhenTrainerDoesNotOwnTraining() throws Exception {
        doThrow(new AccessDeniedException(TRAINER_ROLE_REQUIRED_MESSAGE))
                .when(facade).deleteTraining(TRAINEE_USERNAME, 42L);

        MvcResult result = mockMvc.perform(delete(TRAININGS_PATH + "/42")
                        .principal(principal(TRAINEE_USERNAME)))
                .andExpect(status().isForbidden())
                .andReturn();

        assertEquals(TRAINER_ROLE_REQUIRED_MESSAGE, json(result).path(FIELD_DETAIL).asString());
    }

    private static JsonNode json(MvcResult result) throws Exception {
        return JSON.readTree(result.getResponse().getContentAsString());
    }

    private static Principal principal(String username) {
        return () -> username;
    }
}
