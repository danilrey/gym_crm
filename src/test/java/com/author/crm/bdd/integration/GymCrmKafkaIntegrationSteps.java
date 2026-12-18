package com.author.crm.bdd.integration;

import com.author.crm.application.security.JwtTokenProvider;
import com.author.crm.application.service.TrainingService;
import com.author.crm.application.workload.TrainerWorkloadClient;
import com.author.crm.application.workload.TrainerWorkloadEvent;
import com.author.crm.application.workload.WorkloadActionType;
import com.author.crm.bdd.support.BddSupport;
import com.author.crm.domain.model.Training;
import com.author.crm.infrastructure.workload.KafkaTrainerWorkloadClient;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.author.crm.bdd.support.BddConstants.ACTION_DELETE;
import static com.author.crm.bdd.support.BddConstants.API_TRAINEES;
import static com.author.crm.bdd.support.BddConstants.API_TRAINERS;
import static com.author.crm.bdd.support.BddConstants.API_TRAININGS;
import static com.author.crm.bdd.support.BddConstants.API_TRAINING_BY_ID;
import static com.author.crm.bdd.support.BddConstants.AUTO_OFFSET_RESET_LATEST;
import static com.author.crm.bdd.support.BddConstants.BLOCKED_TRAINING_NAME;
import static com.author.crm.bdd.support.BddConstants.DEFAULT_TRAINING_DATE;
import static com.author.crm.bdd.support.BddConstants.DEFAULT_TRAINING_DURATION;
import static com.author.crm.bdd.support.BddConstants.DLT_TOPIC;
import static com.author.crm.bdd.support.BddConstants.FIELD_ACTION_TYPE;
import static com.author.crm.bdd.support.BddConstants.FIELD_TOKEN;
import static com.author.crm.bdd.support.BddConstants.FIELD_USERNAME;
import static com.author.crm.bdd.support.BddConstants.INTEGRATION_TRAINEE_ADDRESS;
import static com.author.crm.bdd.support.BddConstants.INTEGRATION_TRAINEE_DOB;
import static com.author.crm.bdd.support.BddConstants.KAFKA_DRAIN_FLUSH;
import static com.author.crm.bdd.support.BddConstants.KAFKA_DRAIN_WAIT;
import static com.author.crm.bdd.support.BddConstants.KAFKA_NEGATIVE_WAIT;
import static com.author.crm.bdd.support.BddConstants.KAFKA_PARTITION_ZERO;
import static com.author.crm.bdd.support.BddConstants.KAFKA_POLL_STEP;
import static com.author.crm.bdd.support.BddConstants.KAFKA_RECORD_TIMEOUT;
import static com.author.crm.bdd.support.BddConstants.MAIN_TOPIC;
import static com.author.crm.bdd.support.BddConstants.MDC_TRANSACTION_ID;
import static com.author.crm.bdd.support.BddConstants.PARAM_USERNAME;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

public class GymCrmKafkaIntegrationSteps {
    private static final String CONSUMER_GROUP_PREFIX = "bdd-int-group";
    private static final String BLANK_FIRST_NAME = " ";
    private static final String INVALID_EVENT_LAST_NAME = "LastName";
    private static final LocalDate INVALID_EVENT_DATE = LocalDate.of(2026, 6, 15);
    private static final int SINGLE_RECORD_COUNT = 1;
    private static final String MSG_EXPECTED_RECORD = "Expected Kafka record on topic %s for key %s";
    private static final String MSG_EXPECTED_NO_RECORD = "Expected no Kafka record for %s";
    private static final String MSG_EXPECTED_DLT_RECORD = "Expected DLT record for key %s";
    private static final String MSG_ERROR_MISMATCH = "Expected error to contain: %s, actual: %s";

    private final MockMvc mockMvc;
    private final EmbeddedKafkaBroker embeddedKafkaBroker;
    private final JwtTokenProvider jwtTokenProvider;
    private final TrainingService trainingService;
    private final TrainerWorkloadClient workloadClient;

    private final Map<String, UserCredentials> users = new HashMap<>();
    private Consumer<String, String> testConsumer;
    private MvcResult lastResult;
    private Long lastTrainingId;

    public GymCrmKafkaIntegrationSteps(MockMvc mockMvc,
                                       EmbeddedKafkaBroker embeddedKafkaBroker,
                                       JwtTokenProvider jwtTokenProvider,
                                       TrainingService trainingService,
                                       TrainerWorkloadClient workloadClient) {
        this.mockMvc = mockMvc;
        this.embeddedKafkaBroker = embeddedKafkaBroker;
        this.jwtTokenProvider = jwtTokenProvider;
        this.trainingService = trainingService;
        this.workloadClient = workloadClient;
    }

    @Before
    public void openKafkaConsumer() {
        users.clear();
        lastResult = null;
        lastTrainingId = null;

        Map<String, Object> consumerProps = KafkaTestUtils.consumerProps(
                embeddedKafkaBroker, BddSupport.prefixedRandomId(CONSUMER_GROUP_PREFIX), true);
        consumerProps.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, AUTO_OFFSET_RESET_LATEST);
        consumerProps.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        consumerProps.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);

        testConsumer = new DefaultKafkaConsumerFactory<String, String>(consumerProps).createConsumer();
        List<TopicPartition> partitions = List.of(
                new TopicPartition(MAIN_TOPIC, KAFKA_PARTITION_ZERO),
                new TopicPartition(DLT_TOPIC, KAFKA_PARTITION_ZERO));
        testConsumer.assign(partitions);
        testConsumer.seekToEnd(partitions);
        partitions.forEach(testConsumer::position);
    }

    @After
    public void closeKafkaConsumer() {
        MDC.clear();
        if (testConsumer != null) {
            testConsumer.close();
        }
    }

    @Given("an integrated trainer {string} named {string} {string} with specialization {long}")
    public void registerTrainer(String alias, String firstName, String lastName, long specializationId) throws Exception {
        String body = BddSupport.trainerRegistrationJson(firstName, lastName, specializationId);
        MvcResult result = mockMvc.perform(post(API_TRAINERS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andReturn();
        assertEquals(HttpStatus.CREATED.value(), result.getResponse().getStatus());
        saveCredentials(alias, result);
    }

    @Given("an integrated trainee {string} named {string} {string}")
    public void registerTrainee(String alias, String firstName, String lastName) throws Exception {
        String body = BddSupport.traineeRegistrationJson(
                firstName, lastName, INTEGRATION_TRAINEE_DOB, INTEGRATION_TRAINEE_ADDRESS);
        MvcResult result = mockMvc.perform(post(API_TRAINEES)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andReturn();
        assertEquals(HttpStatus.CREATED.value(), result.getResponse().getStatus());
        saveCredentials(alias, result);
    }

    @When("integrated trainer {string} creates training {string} for {string} on {string} with duration {int} and transactionId {string}")
    public void createTraining(String trainerAlias,
                               String trainingName,
                               String traineeAlias,
                               String date,
                               int duration,
                               String transactionId) throws Exception {
        var trainer = users.get(trainerAlias);
        var trainee = users.get(traineeAlias);
        String body = BddSupport.trainingCreationJson(trainee.username(), trainer.username(), trainingName, date, duration);
        lastResult = mockMvc.perform(post(API_TRAININGS)
                        .header(HttpHeaders.AUTHORIZATION, BddSupport.bearerHeader(trainer.token()))
                        .header(KafkaTrainerWorkloadClient.TRANSACTION_HEADER, transactionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andReturn();

        if (lastResult.getResponse().getStatus() == HttpStatus.CREATED.value()) {
            trainingService.getTrainerTrainings(trainer.username(), null).stream()
                    .max(Comparator.comparing(Training::getId))
                    .ifPresent(training -> lastTrainingId = training.getId());
        }
    }

    @Given("topic {string} has been drained for {string}")
    public void drainTopicForTrainer(String topic, String trainerAlias) {
        String username = users.get(trainerAlias).username();
        pollMatchingRecords(topic, username, SINGLE_RECORD_COUNT, KAFKA_DRAIN_WAIT);
        testConsumer.poll(KAFKA_DRAIN_FLUSH);
    }

    @When("integrated trainer {string} deletes the last created training with transactionId {string}")
    public void deleteLastTraining(String trainerAlias, String transactionId) throws Exception {
        var trainer = users.get(trainerAlias);
        assertNotNull(lastTrainingId);
        lastResult = mockMvc.perform(delete(API_TRAINING_BY_ID, lastTrainingId)
                        .header(HttpHeaders.AUTHORIZATION, BddSupport.bearerHeader(trainer.token()))
                        .header(KafkaTrainerWorkloadClient.TRANSACTION_HEADER, transactionId))
                .andReturn();
    }

    @When("integrated trainee {string} deletes their own profile with transactionId {string}")
    public void deleteTrainee(String traineeAlias, String transactionId) throws Exception {
        var trainee = users.get(traineeAlias);
        lastResult = mockMvc.perform(delete(API_TRAINEES)
                        .param(PARAM_USERNAME, trainee.username())
                        .header(HttpHeaders.AUTHORIZATION, BddSupport.bearerHeader(trainee.token()))
                        .header(KafkaTrainerWorkloadClient.TRANSACTION_HEADER, transactionId))
                .andReturn();
    }

    @When("integrated trainer {string} tries to create a training for trainer {string} and trainee {string}")
    public void unauthorizedCreateTraining(String callerAlias, String trainerAlias, String traineeAlias) throws Exception {
        var caller = users.get(callerAlias);
        var trainer = users.get(trainerAlias);
        var trainee = users.get(traineeAlias);
        String body = BddSupport.trainingCreationJson(
                trainee.username(), trainer.username(), BLOCKED_TRAINING_NAME, DEFAULT_TRAINING_DATE, DEFAULT_TRAINING_DURATION);
        lastResult = mockMvc.perform(post(API_TRAININGS)
                        .header(HttpHeaders.AUTHORIZATION, BddSupport.bearerHeader(caller.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andReturn();
    }

    @When("an invalid workload event missing trainerFirstName is dispatched for {string} with transactionId {string}")
    public void dispatchInvalidWorkloadEvent(String trainerUsername, String transactionId) {
        try (MDC.MDCCloseable ignored = MDC.putCloseable(MDC_TRANSACTION_ID, transactionId)) {
            TrainerWorkloadEvent invalidEvent = new TrainerWorkloadEvent(
                    trainerUsername,
                    BLANK_FIRST_NAME,
                    INVALID_EVENT_LAST_NAME,
                    true,
                    INVALID_EVENT_DATE,
                    DEFAULT_TRAINING_DURATION,
                    WorkloadActionType.ADD
            );
            workloadClient.updateWorkload(invalidEvent);
        }
    }

    @Then("the integrated response status should be {int}")
    public void assertStatus(int expectedStatus) {
        assertEquals(expectedStatus, lastResult.getResponse().getStatus());
    }

    @Then("topic {string} should receive a record for {string} with action {string}, duration {int}, date {string}, valid service JWT, and transactionId {string}")
    public void assertRecordReceived(String topic,
                                     String trainerAlias,
                                     String expectedAction,
                                     int expectedDuration,
                                     String expectedDate,
                                     String expectedTransactionId) {
        String username = users.get(trainerAlias).username();
        List<ConsumerRecord<String, String>> records = pollMatchingRecords(topic, username, SINGLE_RECORD_COUNT, KAFKA_RECORD_TIMEOUT);
        assertFalse(records.isEmpty(), String.format(MSG_EXPECTED_RECORD, topic, username));

        ConsumerRecord<String, String> record = records.get(records.size() - 1);
        assertEquals(expectedTransactionId, BddSupport.headerValue(record.headers(), KafkaTrainerWorkloadClient.TRANSACTION_HEADER));
        BddSupport.assertValidServiceJwt(BddSupport.headerValue(record.headers(), HttpHeaders.AUTHORIZATION), jwtTokenProvider);
        BddSupport.assertWorkloadEventJson(record.value(), username, expectedAction, expectedDuration, expectedDate);
    }

    @Then("topic {string} should receive {int} DELETE records for {string} with transactionId {string}")
    public void assertDeleteRecordsReceived(String topic, int expectedCount, String trainerAlias, String expectedTransactionId) {
        String username = users.get(trainerAlias).username();
        List<ConsumerRecord<String, String>> records = pollMatchingRecords(topic, username, expectedCount, KAFKA_RECORD_TIMEOUT);
        List<ConsumerRecord<String, String>> matching = records.stream()
                .filter(record -> expectedTransactionId.equals(
                        BddSupport.headerValue(record.headers(), KafkaTrainerWorkloadClient.TRANSACTION_HEADER)))
                .filter(record -> ACTION_DELETE.equals(
                        BddSupport.jsonMapper().readTree(record.value()).path(FIELD_ACTION_TYPE).asString()))
                .toList();
        assertEquals(expectedCount, matching.size());
    }

    @Then("topic {string} should receive no record for {string}")
    public void assertNoRecordReceived(String topic, String trainerAlias) {
        String username = users.get(trainerAlias).username();
        List<ConsumerRecord<String, String>> records = pollMatchingRecords(topic, username, SINGLE_RECORD_COUNT, KAFKA_NEGATIVE_WAIT);
        assertTrue(records.isEmpty(), String.format(MSG_EXPECTED_NO_RECORD, username));
    }

    @Then("topic {string} should receive a DLT record for key {string} with transactionId {string} and error containing {string}")
    public void assertDltRecordReceived(String topic, String key, String expectedTransactionId, String expectedErrorSubstring) {
        List<ConsumerRecord<String, String>> records = pollMatchingRecords(topic, key, SINGLE_RECORD_COUNT, KAFKA_RECORD_TIMEOUT);
        assertFalse(records.isEmpty(), String.format(MSG_EXPECTED_DLT_RECORD, key));

        ConsumerRecord<String, String> record = records.get(records.size() - 1);
        assertEquals(expectedTransactionId, BddSupport.headerValue(record.headers(), KafkaTrainerWorkloadClient.TRANSACTION_HEADER));
        String error = BddSupport.headerValue(record.headers(), KafkaTrainerWorkloadClient.ERROR_HEADER);
        assertNotNull(error);
        assertTrue(error.contains(expectedErrorSubstring), String.format(MSG_ERROR_MISMATCH, expectedErrorSubstring, error));
    }

    private List<ConsumerRecord<String, String>> pollMatchingRecords(String topic, String key, int expectedCount, Duration timeout) {
        List<ConsumerRecord<String, String>> matched = new ArrayList<>();
        long deadline = System.currentTimeMillis() + timeout.toMillis();

        while (System.currentTimeMillis() < deadline && matched.size() < expectedCount) {
            ConsumerRecords<String, String> polled = testConsumer.poll(KAFKA_POLL_STEP);
            for (ConsumerRecord<String, String> record : polled.records(topic)) {
                if (key.equals(record.key())) {
                    matched.add(record);
                }
            }
        }
        return matched;
    }

    private void saveCredentials(String alias, MvcResult result) throws Exception {
        JsonNode body = BddSupport.jsonMapper().readTree(result.getResponse().getContentAsString());
        users.put(alias, new UserCredentials(body.path(FIELD_USERNAME).asString(), body.path(FIELD_TOKEN).asString()));
    }

    private record UserCredentials(String username, String token) {
    }
}
