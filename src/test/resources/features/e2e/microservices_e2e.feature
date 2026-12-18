Feature: End-to-End Integration between Gym CRM and Trainer Workload Service via Kafka
  As a system operator running the Docker Compose microservices stack
  I want training additions and deletions in gym-crm to asynchronously update trainer-workload-service
  So that trainer monthly hours stay consistent across microservices

  Scenario: Adding a training and cascade-deleting the trainee updates trainer workload asynchronously
    Given a live trainer "e2eCoach" registered in gym-crm with specialization 1
    And a live trainee "e2eStudent" registered in gym-crm
    When live trainer "e2eCoach" creates a training "E2E Yoga" for "e2eStudent" on "2026-11-15" with duration 90
    Then the live gym-crm response status should be 201
    And trainer-workload-service should eventually report 90 minutes for "e2eCoach" in year 2026 month 11
    When live trainee "e2eStudent" deletes their profile in gym-crm
    Then the live gym-crm response status should be 200
    And trainer-workload-service should eventually report 0 minutes for "e2eCoach" in year 2026 month 11

  Scenario: Negative cross-service security and missing-resource checks
    Given a live trainer "e2eSecCoach" registered in gym-crm with specialization 1
    When an unauthenticated client queries workload for "e2eSecCoach" in trainer-workload-service
    Then the live workload service response status should be 401
    When live trainer "e2eSecCoach" queries workload for unknown trainer "No.Such.Trainer.E2E"
    Then the live workload service response status should be 404
