Feature: Gym CRM Trainings and Workload Publishing (Component Tests)
  As an authenticated trainer or trainee
  I want training creations and deletions to emit workload events asynchronously
  So that trainer workload stays accurate without breaking CRM operations on broker errors

  Scenario: Creating a training persists it and publishes an ADD Kafka event with JWT and transactionId
    Given a registered trainer "coach1" named "John" "Coach" with specialization 1
    And a registered trainee "student1" named "Ada" "Student"
    When "coach1" creates a training "Morning Fitness" for "student1" on "2026-06-15" with duration 60 and transactionId "comp-tx-add-001"
    Then the response status should be 201
    And 1 Kafka message should be published to topic "trainer-workload-events"
    And the last Kafka message should have key matching "coach1", action "ADD", duration 60, date "2026-06-15", valid service JWT, and transactionId "comp-tx-add-001"

  Scenario: Directly deleting a training removes it and publishes a DELETE Kafka event
    Given a registered trainer "coach2" named "Elena" "Yoga" with specialization 2
    And a registered trainee "student2" named "Liam" "Reed"
    And "coach2" creates a training "Evening Yoga" for "student2" on "2026-07-10" with duration 45 and transactionId "comp-tx-pre-del"
    When "coach2" deletes the last created training with transactionId "comp-tx-del-002"
    Then the response status should be 200
    And the last Kafka message should have key matching "coach2", action "DELETE", duration 45, date "2026-07-10", valid service JWT, and transactionId "comp-tx-del-002"

  Scenario: Deleting a trainee cascades trainings and publishes DELETE Kafka events for each training
    Given a registered trainer "coach3" named "Omar" "Box" with specialization 1
    And a registered trainee "student3" named "Nina" "Park"
    And "coach3" creates a training "Session One" for "student3" on "2026-08-01" with duration 30 and transactionId "comp-tx-c1"
    And "coach3" creates a training "Session Two" for "student3" on "2026-08-02" with duration 50 and transactionId "comp-tx-c2"
    When "student3" deletes their own trainee profile with transactionId "comp-tx-cascade"
    Then the response status should be 200
    And 2 DELETE Kafka messages should be published for "coach3" with transactionId "comp-tx-cascade"

  Scenario: Negative training creation scenarios do not publish Kafka messages
    Given a registered trainer "coach4" named "Paul" "West" with specialization 1
    And a registered trainer "otherCoach" named "Sam" "East" with specialization 1
    And a registered trainee "student4" named "Eva" "North"
    When "otherCoach" attempts to create a training for trainer "coach4" and trainee "student4" with duration 60
    Then the response status should be 403
    And no Kafka messages should have been published since reset
    When "coach4" creates a training "Invalid Session" for "student4" on "2026-09-01" with duration 0 and transactionId "comp-tx-bad-dur"
    Then the response status should be 400
    And no Kafka messages should have been published since reset
    When "coach4" creates a training "Missing Trainee" for unknown trainee "Ghost.User" on "2026-09-01" with duration 60
    Then the response status should be 404
    And no Kafka messages should have been published since reset

  Scenario: Negative training deletion scenarios return 403 and 404 without publishing Kafka messages
    Given a registered trainer "coach5" named "Kate" "Swift" with specialization 1
    And a registered trainer "intruderCoach" named "Greg" "Noise" with specialization 1
    And a registered trainee "student5" named "Noah" "Calm"
    And "coach5" creates a training "Protected Session" for "student5" on "2026-09-12" with duration 40 and transactionId "comp-tx-prot"
    When Kafka capture is reset
    And "intruderCoach" attempts to delete the last created training
    Then the response status should be 403
    And no Kafka messages should have been published since reset
    When "coach5" deletes training id 999999
    Then the response status should be 404
    And no Kafka messages should have been published since reset

  Scenario: Circuit breaker fallback keeps training creation succeeding when Kafka broker fails
    Given a registered trainer "coach6" named "Max" "Resilient" with specialization 1
    And a registered trainee "student6" named "Zoe" "Safe"
    And the Kafka broker is failing on send
    When "coach6" creates a training "Resilient Session" for "student6" on "2026-10-05" with duration 60 and transactionId "comp-tx-cb-001"
    Then the response status should be 201
