Feature: Gym CRM Authentication and Profile Management (Component Tests)
  As a gym user (trainee or trainer)
  I want to register, authenticate, and manage my profile securely
  So that only authorized owners can access and modify their accounts

  Scenario: Register trainee, fetch profile, update profile, and deactivate account
    When a trainee registers with first name "Alice", last name "Wonder", date of birth "1995-04-10", and address "Oak Street 1"
    Then the response status should be 201
    And the response should contain generated credentials and a Bearer JWT token for "trainee"
    When "trainee" requests their own trainee profile
    Then the response status should be 200
    And the profile first name should be "Alice" and active status should be true
    When "trainee" updates their trainee profile to first name "Alicia", last name "Wonder", address "Pine Road 5", active true
    Then the response status should be 200
    And the profile first name should be "Alicia" and active status should be true
    When "trainee" changes their trainee active status to false
    Then the response status should be 200
    When "trainee" changes their trainee active status to false
    Then the response status should be 409

  Scenario: Register trainer, login with generated credentials, and logout revoking JWT
    When a trainer registers with first name "Marcus", last name "Strong", and specialization 1
    Then the response status should be 201
    And the response should contain generated credentials and a Bearer JWT token for "trainer"
    When "trainer" logs in with valid credentials
    Then the response status should be 200
    And the response should contain a fresh Bearer JWT token for "trainer"
    When "trainer" logs out
    Then the response status should be 200
    When "trainer" requests their own trainer profile
    Then the response status should be 401

  Scenario: Reject unauthenticated access and cross-user profile access
    Given a registered trainee "traineeA" named "Clara" "Bell"
    And a registered trainee "traineeB" named "Diana" "Hill"
    When an anonymous client requests trainee profile for "traineeA"
    Then the response status should be 401
    When "traineeB" requests trainee profile belonging to "traineeA"
    Then the response status should be 403

  Scenario: Reject invalid registration payload with 400 Bad Request
    When a trainee registers with first name "", last name "Invalid", date of birth "2099-01-01", and address "Future St"
    Then the response status should be 400

  Scenario: Lock account after repeated failed login attempts (brute-force protection)
    Given a registered trainer "lockedTrainer" named "Victor" "Lock" with specialization 1
    When "lockedTrainer" attempts to login 3 times with wrong password "wrong-pass"
    Then the response status should be 401
    When "lockedTrainer" logs in with valid credentials
    Then the response status should be 429
