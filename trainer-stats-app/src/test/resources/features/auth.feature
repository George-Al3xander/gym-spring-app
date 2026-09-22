Feature: Authentication and Authorization

  Background:
    Given trainer "auth.test.user" has a workload of 100 seconds for 01/2026

  Scenario: Reject request with no credentials at all
    When I request the workload for trainer "auth.test.user" without any credentials
    Then the response status should be 401

  Scenario: Reject request with an invalid internal API key
    When I request the workload for trainer "auth.test.user" with an invalid internal API key
    Then the response status should be 401

  Scenario: Reject request with a blank internal API key
    When I request the workload for trainer "auth.test.user" with a blank internal API key
    Then the response status should be 401

  Scenario: Accept request with only a valid internal API key
    When I request the workload for trainer "auth.test.user" with a valid internal API key
    Then the response status should be 200

  Scenario: Reject request with only a valid JWT and no internal API key
    Given a valid JWT token exists for user "some.jwt.user"
    When I request the workload for trainer "auth.test.user" using only the JWT token
    Then the response status should be 401

  Scenario: Reject request with only an expired JWT and no internal API key
    Given an expired JWT token exists for user "some.jwt.user"
    When I request the workload for trainer "auth.test.user" using only the JWT token
    Then the response status should be 401

  Scenario: Accept request with both a valid internal API key and a valid JWT
    Given a valid JWT token exists for user "some.jwt.user"
    When I request the workload for trainer "auth.test.user" with a valid internal API key and the JWT token
    Then the response status should be 200

  Scenario: A malformed JWT causes a graceful rejection
    Given a malformed JWT token exists
    When I request the workload for trainer "auth.test.user" using only the JWT token
    Then the response status should be 401

  Scenario: Documentation endpoints are still gated by the internal API key filter despite being permitAll
    When I request the actuator health endpoint without any credentials
    Then the response status should be 401