Feature: Gym CRM to Kafka Broker Integration (Embedded Kafka)
  As the Gym CRM microservice
  I want training lifecycle changes to be published asynchronously to real Kafka topics
  So that downstream trainer-workload-service receives ordered, authenticated, traceable events

  Scenario: Creating a training delivers an ADD record to the real Kafka topic with JWT and transactionId
    Given an integrated trainer "intCoach1" named "Arthur" "Pendragon" with specialization 1
    And an integrated trainee "intTrainee1" named "Merlin" "Sage"
    When integrated trainer "intCoach1" creates training "Sword Cardio" for "intTrainee1" on "2026-06-20" with duration 75 and transactionId "int-tx-add-01"
    Then the integrated response status should be 201
    And topic "trainer-workload-events" should receive a record for "intCoach1" with action "ADD", duration 75, date "2026-06-20", valid service JWT, and transactionId "int-tx-add-01"

  Scenario: Direct training deletion delivers a DELETE record to the real Kafka topic
    Given an integrated trainer "intCoach2" named "Freya" "Run" with specialization 1
    And an integrated trainee "intTrainee2" named "Loki" "Sprint"
    And integrated trainer "intCoach2" creates training "Sprint Drill" for "intTrainee2" on "2026-07-05" with duration 40 and transactionId "int-tx-pre-del"
    And topic "trainer-workload-events" has been drained for "intCoach2"
    When integrated trainer "intCoach2" deletes the last created training with transactionId "int-tx-del-02"
    Then the integrated response status should be 200
    And topic "trainer-workload-events" should receive a record for "intCoach2" with action "DELETE", duration 40, date "2026-07-05", valid service JWT, and transactionId "int-tx-del-02"

  Scenario: Trainee cascade deletion delivers DELETE records for all trainee trainings to Kafka
    Given an integrated trainer "intCoach3" named "Hera" "Lift" with specialization 1
    And an integrated trainee "intTrainee3" named "Apollo" "Fit"
    And integrated trainer "intCoach3" creates training "Lift A" for "intTrainee3" on "2026-08-10" with duration 30 and transactionId "int-tx-c1"
    And integrated trainer "intCoach3" creates training "Lift B" for "intTrainee3" on "2026-08-11" with duration 50 and transactionId "int-tx-c2"
    And topic "trainer-workload-events" has been drained for "intCoach3"
    When integrated trainee "intTrainee3" deletes their own profile with transactionId "int-tx-cascade-03"
    Then the integrated response status should be 200
    And topic "trainer-workload-events" should receive 2 DELETE records for "intCoach3" with transactionId "int-tx-cascade-03"

  Scenario: Unauthorized training creation is rejected and delivers nothing to Kafka
    Given an integrated trainer "intCoach4" named "Athena" "Guard" with specialization 1
    And an integrated trainer "intOther4" named "Ares" "Intruder" with specialization 1
    And an integrated trainee "intTrainee4" named "Hermes" "Fast"
    When integrated trainer "intOther4" tries to create a training for trainer "intCoach4" and trainee "intTrainee4"
    Then the integrated response status should be 403
    And topic "trainer-workload-events" should receive no record for "intCoach4"

  Scenario: Invalid workload event missing required fields is routed to the real Dead Letter Topic
    When an invalid workload event missing trainerFirstName is dispatched for "Broken.Trainer" with transactionId "int-tx-dlt-01"
    Then topic "trainer-workload-events.dlt" should receive a DLT record for key "Broken.Trainer" with transactionId "int-tx-dlt-01" and error containing "trainerFirstName"
