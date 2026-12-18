package com.author.crm.bdd.component;

import com.author.crm.application.security.JwtTokenProvider;
import com.author.crm.application.service.TrainingService;
import com.author.crm.bdd.support.BddConstants;
import com.author.crm.bdd.support.BddSupport;
import com.author.crm.domain.model.Training;
import com.author.crm.infrastructure.workload.KafkaTrainerWorkloadClient;
import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.mockito.Mockito;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static com.author.crm.bdd.support.BddConstants.ACTION_DELETE;
import static com.author.crm.bdd.support.BddConstants.API_AUTH_LOGIN;
import static com.author.crm.bdd.support.BddConstants.API_AUTH_LOGOUT;
import static com.author.crm.bdd.support.BddConstants.API_TRAINEES;
import static com.author.crm.bdd.support.BddConstants.API_TRAINEES_STATUS;
import static com.author.crm.bdd.support.BddConstants.API_TRAINERS;
import static com.author.crm.bdd.support.BddConstants.API_TRAININGS;
import static com.author.crm.bdd.support.BddConstants.API_TRAINING_BY_ID;
import static com.author.crm.bdd.support.BddConstants.DEFAULT_TRAINEE_ADDRESS;
import static com.author.crm.bdd.support.BddConstants.DEFAULT_TRAINEE_DOB;
import static com.author.crm.bdd.support.BddConstants.DEFAULT_TRAINING_DATE;
import static com.author.crm.bdd.support.BddConstants.FIELD_ACTION_TYPE;
import static com.author.crm.bdd.support.BddConstants.FIELD_ADDRESS;
import static com.author.crm.bdd.support.BddConstants.FIELD_DATE_OF_BIRTH;
import static com.author.crm.bdd.support.BddConstants.FIELD_FIRST_NAME;
import static com.author.crm.bdd.support.BddConstants.FIELD_IS_ACTIVE;
import static com.author.crm.bdd.support.BddConstants.FIELD_LAST_NAME;
import static com.author.crm.bdd.support.BddConstants.FIELD_PASSWORD;
import static com.author.crm.bdd.support.BddConstants.FIELD_TOKEN;
import static com.author.crm.bdd.support.BddConstants.FIELD_TOKEN_TYPE;
import static com.author.crm.bdd.support.BddConstants.FIELD_USERNAME;
import static com.author.crm.bdd.support.BddConstants.PARAM_USERNAME;
import static com.author.crm.bdd.support.BddConstants.TOKEN_TYPE_BEARER;
import static com.author.crm.bdd.support.BddConstants.UNAUTHORIZED_TRAINING_NAME;
import static com.author.crm.bdd.support.BddConstants.UPDATED_TRAINEE_DOB;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

public class GymCrmComponentSteps {
    private static final String SIMULATED_KAFKA_OUTAGE = "Simulated Kafka broker outage";

    private final MockMvc mockMvc;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final JwtTokenProvider jwtTokenProvider;
    private final TrainingService trainingService;
    private final ComponentScenarioContext context;

    public GymCrmComponentSteps(MockMvc mockMvc,
                                KafkaTemplate<String, String> kafkaTemplate,
                                JwtTokenProvider jwtTokenProvider,
                                TrainingService trainingService,
                                ComponentScenarioContext context) {
        this.mockMvc = mockMvc;
        this.kafkaTemplate = kafkaTemplate;
        this.jwtTokenProvider = jwtTokenProvider;
        this.trainingService = trainingService;
        this.context = context;
    }

    @Before
    @SuppressWarnings("unchecked")
    public void setUpScenario() {
        context.reset();
        Mockito.reset(kafkaTemplate);
        when(kafkaTemplate.send(any(ProducerRecord.class))).thenAnswer(invocation -> {
            ProducerRecord<String, String> record = invocation.getArgument(0);
            context.publishedRecords().add(record);

            return CompletableFuture.completedFuture(null);
        });
    }

    @When("a trainee registers with first name {string}, last name {string}, date of birth {string}, and address {string}")
    public void traineeRegisters(String firstName, String lastName, String dob, String address) throws Exception {
        String body = BddSupport.traineeRegistrationJson(firstName, lastName, dob, address);
        context.setLastResult(postJson(API_TRAINEES, body));
    }

    @When("a trainer registers with first name {string}, last name {string}, and specialization {long}")
    public void trainerRegisters(String firstName, String lastName, long specializationId) throws Exception {
        String body = BddSupport.trainerRegistrationJson(firstName, lastName, specializationId);
        context.setLastResult(postJson(API_TRAINERS, body));
    }

    @Given("a registered trainee {string} named {string} {string}")
    public void registeredTrainee(String alias, String firstName, String lastName) throws Exception {
        traineeRegisters(firstName, lastName, DEFAULT_TRAINEE_DOB, DEFAULT_TRAINEE_ADDRESS);
        assertEquals(HttpStatus.CREATED.value(), context.lastResult().getResponse().getStatus());
        saveCredentials(alias);
    }

    @Given("a registered trainer {string} named {string} {string} with specialization {long}")
    public void registeredTrainer(String alias, String firstName, String lastName, long specializationId) throws Exception {
        trainerRegisters(firstName, lastName, specializationId);
        assertEquals(HttpStatus.CREATED.value(), context.lastResult().getResponse().getStatus());
        saveCredentials(alias);
    }

    @Given("the Kafka broker is failing on send")
    @SuppressWarnings("unchecked")
    public void kafkaBrokerFailing() {
        Mockito.reset(kafkaTemplate);
        when(kafkaTemplate.send(any(ProducerRecord.class)))
                .thenThrow(new RuntimeException(SIMULATED_KAFKA_OUTAGE));
    }

    @When("Kafka capture is reset")
    public void resetKafkaCapture() {
        context.clearPublishedRecords();
    }

    @Then("the response should contain generated credentials and a Bearer JWT token for {string}")
    public void responseContainsCredentials(String alias) throws Exception {
        JsonNode body = lastJson();
        assertFalse(body.path(FIELD_USERNAME).asString().isBlank());
        assertFalse(body.path(FIELD_PASSWORD).asString().isBlank());
        assertFalse(body.path(FIELD_TOKEN).asString().isBlank());
        assertEquals(TOKEN_TYPE_BEARER, body.path(FIELD_TOKEN_TYPE).asString());
        saveCredentials(alias);
    }

    @Then("the response should contain a fresh Bearer JWT token for {string}")
    public void responseContainsFreshToken(String alias) throws Exception {
        JsonNode body = lastJson();
        String token = body.path(FIELD_TOKEN).asString();
        assertFalse(token.isBlank());
        assertEquals(TOKEN_TYPE_BEARER, body.path(FIELD_TOKEN_TYPE).asString());
        context.updateToken(alias, token);
    }

    @When("{string} requests their own trainee profile")
    public void requestsOwnTraineeProfile(String alias) throws Exception {
        var user = context.user(alias);
        context.setLastResult(getProfile(API_TRAINEES, user.username(), user.token()));
    }

    @When("{string} requests their own trainer profile")
    public void requestsOwnTrainerProfile(String alias) throws Exception {
        var user = context.user(alias);
        context.setLastResult(getProfile(API_TRAINERS, user.username(), user.token()));
    }

    @When("an anonymous client requests trainee profile for {string}")
    public void anonymousRequestsTraineeProfile(String alias) throws Exception {
        var user = context.user(alias);
        MvcResult result = mockMvc.perform(get(API_TRAINEES).param(PARAM_USERNAME, user.username())).andReturn();
        context.setLastResult(result);
    }

    @When("{string} requests trainee profile belonging to {string}")
    public void requestsOtherTraineeProfile(String callerAlias, String targetAlias) throws Exception {
        var caller = context.user(callerAlias);
        var target = context.user(targetAlias);
        context.setLastResult(getProfile(API_TRAINEES, target.username(), caller.token()));
    }

    @When("{string} updates their trainee profile to first name {string}, last name {string}, address {string}, active {word}")
    public void updatesTraineeProfile(String alias, String firstName, String lastName, String address, String active) throws Exception {
        var user = context.user(alias);
        String body = BddSupport.jsonMapper().writeValueAsString(Map.of(
                FIELD_USERNAME, user.username(),
                FIELD_FIRST_NAME, firstName,
                FIELD_LAST_NAME, lastName,
                FIELD_DATE_OF_BIRTH, UPDATED_TRAINEE_DOB,
                FIELD_ADDRESS, address,
                FIELD_IS_ACTIVE, Boolean.parseBoolean(active)
        ));
        MvcResult result = mockMvc.perform(put(API_TRAINEES)
                        .header(HttpHeaders.AUTHORIZATION, BddSupport.bearerHeader(user.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andReturn();
        context.setLastResult(result);
    }

    @When("{string} changes their trainee active status to {word}")
    public void changesTraineeActiveStatus(String alias, String active) throws Exception {
        var user = context.user(alias);
        String body = BddSupport.jsonMapper().writeValueAsString(Map.of(
                FIELD_USERNAME, user.username(),
                FIELD_IS_ACTIVE, Boolean.parseBoolean(active)
        ));
        MvcResult result = mockMvc.perform(patch(API_TRAINEES_STATUS)
                        .header(HttpHeaders.AUTHORIZATION, BddSupport.bearerHeader(user.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andReturn();
        context.setLastResult(result);
    }

    @When("{string} logs in with valid credentials")
    public void logsInWithValidCredentials(String alias) throws Exception {
        var user = context.user(alias);
        performLogin(user.username(), user.password());
    }

    @When("{string} attempts to login {int} times with wrong password {string}")
    public void attemptsWrongLogin(String alias, int attempts, String wrongPassword) throws Exception {
        var user = context.user(alias);
        for (int i = 0; i < attempts; i++) {
            performLogin(user.username(), wrongPassword);
        }
    }

    @When("{string} logs out")
    public void logsOut(String alias) throws Exception {
        var user = context.user(alias);
        MvcResult result = mockMvc.perform(post(API_AUTH_LOGOUT)
                        .header(HttpHeaders.AUTHORIZATION, BddSupport.bearerHeader(user.token())))
                .andReturn();
        context.setLastResult(result);
    }

    @When("{string} creates a training {string} for {string} on {string} with duration {int} and transactionId {string}")
    public void createsTraining(String trainerAlias,
                                String trainingName,
                                String traineeAlias,
                                String date,
                                int duration,
                                String transactionId) throws Exception {
        var trainer = context.user(trainerAlias);
        var trainee = context.user(traineeAlias);
        String body = BddSupport.trainingCreationJson(trainee.username(), trainer.username(), trainingName, date, duration);
        MvcResult result = mockMvc.perform(post(API_TRAININGS)
                        .header(HttpHeaders.AUTHORIZATION, BddSupport.bearerHeader(trainer.token()))
                        .header(KafkaTrainerWorkloadClient.TRANSACTION_HEADER, transactionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andReturn();
        context.setLastResult(result);
        if (result.getResponse().getStatus() == HttpStatus.CREATED.value()) {
            trainingService.getTrainerTrainings(trainer.username(), null).stream()
                    .max(Comparator.comparing(Training::getId))
                    .ifPresent(training -> context.setLastTrainingId(training.getId()));
        }
    }

    @When("{string} attempts to create a training for trainer {string} and trainee {string} with duration {int}")
    public void attemptsCreateForOtherTrainer(String callerAlias, String trainerAlias, String traineeAlias, int duration) throws Exception {
        var caller = context.user(callerAlias);
        var trainer = context.user(trainerAlias);
        var trainee = context.user(traineeAlias);
        String body = BddSupport.trainingCreationJson(
                trainee.username(), trainer.username(), UNAUTHORIZED_TRAINING_NAME, DEFAULT_TRAINING_DATE, duration);
        context.setLastResult(postAuthenticatedJson(caller.token(), body));
    }

    @When("{string} creates a training {string} for unknown trainee {string} on {string} with duration {int}")
    public void createsTrainingForUnknownTrainee(String trainerAlias,
                                                 String trainingName,
                                                 String unknownTraineeUsername,
                                                 String date,
                                                 int duration) throws Exception {
        var trainer = context.user(trainerAlias);
        String body = BddSupport.trainingCreationJson(
                unknownTraineeUsername, trainer.username(), trainingName, date, duration);
        context.setLastResult(postAuthenticatedJson(trainer.token(), body));
    }

    @When("{string} deletes the last created training with transactionId {string}")
    public void deletesLastTraining(String trainerAlias, String transactionId) throws Exception {
        var trainer = context.user(trainerAlias);
        assertNotNull(context.lastTrainingId());
        MvcResult result = mockMvc.perform(delete(API_TRAINING_BY_ID, context.lastTrainingId())
                        .header(HttpHeaders.AUTHORIZATION, BddSupport.bearerHeader(trainer.token()))
                        .header(KafkaTrainerWorkloadClient.TRANSACTION_HEADER, transactionId))
                .andReturn();
        context.setLastResult(result);
    }

    @When("{string} attempts to delete the last created training")
    public void attemptsToDeleteLastTraining(String callerAlias) throws Exception {
        var caller = context.user(callerAlias);
        assertNotNull(context.lastTrainingId());
        MvcResult result = mockMvc.perform(delete(API_TRAINING_BY_ID, context.lastTrainingId())
                        .header(HttpHeaders.AUTHORIZATION, BddSupport.bearerHeader(caller.token())))
                .andReturn();
        context.setLastResult(result);
    }

    @When("{string} deletes training id {long}")
    public void deletesTrainingById(String trainerAlias, long trainingId) throws Exception {
        var trainer = context.user(trainerAlias);
        MvcResult result = mockMvc.perform(delete(API_TRAINING_BY_ID, trainingId)
                        .header(HttpHeaders.AUTHORIZATION, BddSupport.bearerHeader(trainer.token())))
                .andReturn();
        context.setLastResult(result);
    }

    @When("{string} deletes their own trainee profile with transactionId {string}")
    public void deletesOwnTraineeProfile(String traineeAlias, String transactionId) throws Exception {
        var trainee = context.user(traineeAlias);
        context.clearPublishedRecords();
        MvcResult result = mockMvc.perform(delete(API_TRAINEES)
                        .param(PARAM_USERNAME, trainee.username())
                        .header(HttpHeaders.AUTHORIZATION, BddSupport.bearerHeader(trainee.token()))
                        .header(KafkaTrainerWorkloadClient.TRANSACTION_HEADER, transactionId))
                .andReturn();
        context.setLastResult(result);
    }

    @Then("the response status should be {int}")
    public void responseStatusShouldBe(int expectedStatus) {
        assertEquals(expectedStatus, context.lastResult().getResponse().getStatus());
    }

    @Then("the profile first name should be {string} and active status should be {word}")
    public void profileShouldHaveNameAndStatus(String expectedFirstName, String expectedActive) throws Exception {
        JsonNode body = lastJson();
        assertEquals(expectedFirstName, body.path(FIELD_FIRST_NAME).asString());
        assertEquals(Boolean.parseBoolean(expectedActive), body.path(FIELD_IS_ACTIVE).asBoolean());
    }

    @Then("{int} Kafka message should be published to topic {string}")
    public void kafkaMessageCount(int expectedCount, String expectedTopic) {
        long actualCount = context.publishedRecords().stream()
                .filter(record -> expectedTopic.equals(record.topic()))
                .count();
        assertEquals(expectedCount, actualCount);
    }

    @Then("the last Kafka message should have key matching {string}, action {string}, duration {int}, date {string}, valid service JWT, and transactionId {string}")
    public void lastKafkaMessageMatches(String trainerAlias,
                                        String expectedAction,
                                        int expectedDuration,
                                        String expectedDate,
                                        String expectedTransactionId) {
        assertFalse(context.publishedRecords().isEmpty());
        ProducerRecord<String, String> record = context.publishedRecords().get(context.publishedRecords().size() - 1);
        String expectedUsername = context.user(trainerAlias).username();

        assertEquals(expectedUsername, record.key());
        assertEquals(expectedTransactionId, BddSupport.headerValue(record.headers(), KafkaTrainerWorkloadClient.TRANSACTION_HEADER));
        BddSupport.assertValidServiceJwt(BddSupport.headerValue(record.headers(), HttpHeaders.AUTHORIZATION), jwtTokenProvider);
        BddSupport.assertWorkloadEventJson(record.value(), expectedUsername, expectedAction, expectedDuration, expectedDate);
    }

    @Then("{int} DELETE Kafka messages should be published for {string} with transactionId {string}")
    public void deleteKafkaMessagesPublished(int expectedCount, String trainerAlias, String expectedTransactionId) {
        String expectedUsername = context.user(trainerAlias).username();
        List<ProducerRecord<String, String>> matching = context.publishedRecords().stream()
                .filter(record -> expectedUsername.equals(record.key()))
                .filter(record -> expectedTransactionId.equals(
                        BddSupport.headerValue(record.headers(), KafkaTrainerWorkloadClient.TRANSACTION_HEADER)))
                .filter(record -> ACTION_DELETE.equals(
                        BddSupport.jsonMapper().readTree(record.value()).path(FIELD_ACTION_TYPE).asString()))
                .toList();
        assertEquals(expectedCount, matching.size());
    }

    @Then("no Kafka messages should have been published since reset")
    public void noKafkaMessagesPublished() {
        assertTrue(context.publishedRecords().isEmpty());
    }

    private MvcResult postJson(String path, String body) throws Exception {
        return mockMvc.perform(post(path)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andReturn();
    }

    private MvcResult postAuthenticatedJson(String token, String body) throws Exception {
        return mockMvc.perform(post(BddConstants.API_TRAININGS)
                        .header(HttpHeaders.AUTHORIZATION, BddSupport.bearerHeader(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andReturn();
    }

    private MvcResult getProfile(String path, String username, String token) throws Exception {
        return mockMvc.perform(get(path)
                        .param(PARAM_USERNAME, username)
                        .header(HttpHeaders.AUTHORIZATION, BddSupport.bearerHeader(token)))
                .andReturn();
    }

    private void performLogin(String username, String password) throws Exception {
        context.setLastResult(postJson(API_AUTH_LOGIN, BddSupport.loginJson(username, password)));
    }

    private void saveCredentials(String alias) throws Exception {
        JsonNode body = lastJson();

        context.saveUser(
                alias,
                body.path(FIELD_USERNAME).asString(),
                body.path(FIELD_PASSWORD).asString(),
                body.path(FIELD_TOKEN).asString()
        );
    }

    private JsonNode lastJson() throws Exception {
        return BddSupport.jsonMapper().readTree(context.lastResult().getResponse().getContentAsString());
    }
}
