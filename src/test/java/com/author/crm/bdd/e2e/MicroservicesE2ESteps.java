package com.author.crm.bdd.e2e;

import com.author.crm.bdd.support.BddSupport;
import com.author.crm.infrastructure.workload.KafkaTrainerWorkloadClient;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.awaitility.Awaitility;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

import static com.author.crm.bdd.support.BddConstants.API_TRAINEES;
import static com.author.crm.bdd.support.BddConstants.API_TRAINERS;
import static com.author.crm.bdd.support.BddConstants.API_TRAININGS;
import static com.author.crm.bdd.support.BddConstants.API_WORKLOAD_BY_USERNAME;
import static com.author.crm.bdd.support.BddConstants.API_WORKLOAD_MONTHLY;
import static com.author.crm.bdd.support.BddConstants.E2E_AWAIT_TIMEOUT;
import static com.author.crm.bdd.support.BddConstants.E2E_POLL_INTERVAL;
import static com.author.crm.bdd.support.BddConstants.FIELD_TOKEN;
import static com.author.crm.bdd.support.BddConstants.FIELD_TRAINING_SUMMARY_DURATION;
import static com.author.crm.bdd.support.BddConstants.FIELD_USERNAME;
import static com.author.crm.bdd.support.BddConstants.PARAM_USERNAME;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

public class MicroservicesE2ESteps {
    private static final String PROP_GYM_CRM_URL = "e2e.gym-crm.url";
    private static final String ENV_GYM_CRM_URL = "E2E_GYM_CRM_URL";
    private static final String DEFAULT_GYM_CRM_URL = "http://localhost:8080";
    private static final String PROP_WORKLOAD_URL = "e2e.workload.url";
    private static final String ENV_WORKLOAD_URL = "E2E_WORKLOAD_URL";
    private static final String DEFAULT_WORKLOAD_URL = "http://localhost:8081";
    private static final String TRAINER_NAME_FORMAT = "Coach%s";
    private static final String TRAINEE_NAME_FORMAT = "Student%s";
    private static final String LIVE_LAST_NAME = "Live";
    private static final String E2E_TRAINEE_DOB = "1998-06-15";
    private static final String E2E_TRAINEE_ADDRESS = "E2E Street 1";
    private static final String E2E_TRANSACTION_PREFIX = "e2e";
    private static final String MSG_WAITING_FOR_WORKLOAD = "Waiting for workload update (%d min), got HTTP %d: %s";

    private static final String GYM_CRM_BASE_URL =
            System.getProperty(PROP_GYM_CRM_URL, System.getenv().getOrDefault(ENV_GYM_CRM_URL, DEFAULT_GYM_CRM_URL));
    private static final String WORKLOAD_BASE_URL =
            System.getProperty(PROP_WORKLOAD_URL, System.getenv().getOrDefault(ENV_WORKLOAD_URL, DEFAULT_WORKLOAD_URL));

    private final RestClient gymCrmClient = RestClient.builder().baseUrl(GYM_CRM_BASE_URL).build();
    private final RestClient workloadClient = RestClient.builder().baseUrl(WORKLOAD_BASE_URL).build();
    private final Map<String, LiveUser> users = new HashMap<>();

    private int lastGymCrmStatus;
    private int lastWorkloadStatus;

    @Given("a live trainer {string} registered in gym-crm with specialization {long}")
    public void registerLiveTrainer(String alias, long specializationId) {
        String firstName = String.format(TRAINER_NAME_FORMAT, BddSupport.shortRandomSuffix());
        String body = BddSupport.trainerRegistrationJson(firstName, LIVE_LAST_NAME, specializationId);
        registerLiveUser(alias, API_TRAINERS, body);
    }

    @Given("a live trainee {string} registered in gym-crm")
    public void registerLiveTrainee(String alias) {
        String firstName = String.format(TRAINEE_NAME_FORMAT, BddSupport.shortRandomSuffix());
        String body = BddSupport.traineeRegistrationJson(firstName, LIVE_LAST_NAME, E2E_TRAINEE_DOB, E2E_TRAINEE_ADDRESS);
        registerLiveUser(alias, API_TRAINEES, body);
    }

    @When("live trainer {string} creates a training {string} for {string} on {string} with duration {int}")
    public void createLiveTraining(String trainerAlias, String trainingName, String traineeAlias, String date, int duration) {
        LiveUser trainer = users.get(trainerAlias);
        LiveUser trainee = users.get(traineeAlias);
        String body = BddSupport.trainingCreationJson(trainee.username(), trainer.username(), trainingName, date, duration);

        lastGymCrmStatus = executeForStatus(() -> gymCrmClient.post()
                .uri(API_TRAININGS)
                .header(HttpHeaders.AUTHORIZATION, BddSupport.bearerHeader(trainer.token()))
                .header(KafkaTrainerWorkloadClient.TRANSACTION_HEADER, BddSupport.prefixedRandomId(E2E_TRANSACTION_PREFIX))
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toBodilessEntity());
    }

    @When("live trainee {string} deletes their profile in gym-crm")
    public void deleteLiveTrainee(String traineeAlias) {
        LiveUser trainee = users.get(traineeAlias);
        lastGymCrmStatus = executeForStatus(() -> gymCrmClient.delete()
                .uri(uriBuilder -> uriBuilder.path(API_TRAINEES).queryParam(PARAM_USERNAME, trainee.username()).build())
                .header(HttpHeaders.AUTHORIZATION, BddSupport.bearerHeader(trainee.token()))
                .header(KafkaTrainerWorkloadClient.TRANSACTION_HEADER, BddSupport.prefixedRandomId(E2E_TRANSACTION_PREFIX))
                .retrieve()
                .toBodilessEntity());
    }

    @When("an unauthenticated client queries workload for {string} in trainer-workload-service")
    public void unauthenticatedWorkloadQuery(String trainerAlias) {
        LiveUser trainer = users.get(trainerAlias);
        lastWorkloadStatus = executeForStatus(() -> workloadClient.get()
                .uri(API_WORKLOAD_BY_USERNAME, trainer.username())
                .retrieve()
                .toEntity(String.class));
    }

    @When("live trainer {string} queries workload for unknown trainer {string}")
    public void queryUnknownTrainerWorkload(String callerAlias, String unknownTrainerUsername) {
        LiveUser caller = users.get(callerAlias);
        lastWorkloadStatus = executeForStatus(() -> workloadClient.get()
                .uri(API_WORKLOAD_BY_USERNAME, unknownTrainerUsername)
                .header(HttpHeaders.AUTHORIZATION, BddSupport.bearerHeader(caller.token()))
                .retrieve()
                .toEntity(String.class));
    }

    @Then("the live gym-crm response status should be {int}")
    public void assertGymCrmStatus(int expectedStatus) {
        assertEquals(expectedStatus, lastGymCrmStatus);
    }

    @Then("the live workload service response status should be {int}")
    public void assertWorkloadStatus(int expectedStatus) {
        assertEquals(expectedStatus, lastWorkloadStatus);
    }

    @Then("trainer-workload-service should eventually report {int} minutes for {string} in year {int} month {int}")
    public void assertEventuallyWorkloadDuration(int expectedMinutes, String trainerAlias, int year, int month) {
        LiveUser trainer = users.get(trainerAlias);
        Awaitility.await()
                .atMost(E2E_AWAIT_TIMEOUT)
                .pollInterval(E2E_POLL_INTERVAL)
                .untilAsserted(() -> verifyMonthlyWorkload(trainer, year, month, expectedMinutes));
    }

    private void registerLiveUser(String alias, String path, String body) {
        ResponseEntity<String> response = gymCrmClient.post()
                .uri(path)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toEntity(String.class);

        assertEquals(HttpStatus.CREATED.value(), response.getStatusCode().value());
        JsonNode json = BddSupport.jsonMapper().readTree(response.getBody());
        users.put(alias, new LiveUser(json.path(FIELD_USERNAME).asString(), json.path(FIELD_TOKEN).asString()));
    }

    private void verifyMonthlyWorkload(LiveUser trainer, int year, int month, int expectedMinutes) {
        try {
            ResponseEntity<String> response = workloadClient.get()
                    .uri(API_WORKLOAD_MONTHLY, trainer.username(), year, month)
                    .header(HttpHeaders.AUTHORIZATION, BddSupport.bearerHeader(trainer.token()))
                    .retrieve()
                    .toEntity(String.class);
            assertEquals(HttpStatus.OK.value(), response.getStatusCode().value());
            JsonNode json = BddSupport.jsonMapper().readTree(response.getBody());
            assertEquals(expectedMinutes, json.path(FIELD_TRAINING_SUMMARY_DURATION).asInt());
        } catch (RestClientResponseException ex) {
            fail(String.format(MSG_WAITING_FOR_WORKLOAD, expectedMinutes, ex.getStatusCode().value(), ex.getResponseBodyAsString()));
        }
    }

    private static int executeForStatus(Supplier<ResponseEntity<?>> requestSupplier) {
        try {
            return requestSupplier.get().getStatusCode().value();
        } catch (RestClientResponseException ex) {
            return ex.getStatusCode().value();
        }
    }

    private record LiveUser(String username, String token) {
    }
}
