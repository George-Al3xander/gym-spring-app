Feature: Authentication and Authorization

  Scenario: Reject request with no credentials at all
    When I request the list of training types without any credentials
    Then the response status should be 401

  Scenario: Reject request with an invalid internal API key
    When I request the list of training types with an invalid internal API key
    Then the response status should be 401

  Scenario: Reject request with a blank internal API key
    When I request the list of training types with a blank internal API key
    Then the response status should be 401

  Scenario: Accept request with only a valid internal API key
    When I request the list of training types with a valid internal API key
    Then the response status should be 200

  Scenario: Reject request with only a valid JWT and no internal API key
    Given a valid JWT token exists for user "some.jwt.user"
    When I request the list of training types using only the JWT token
    Then the response status should be 401

  Scenario: Reject request with only an expired JWT and no internal API key
    Given an expired JWT token exists for user "some.jwt.user"
    When I request the list of training types using only the JWT token
    Then the response status should be 401

  Scenario: Accept request with both a valid internal API key and a valid JWT
    Given a valid JWT token exists for user "some.jwt.user"
    When I request the list of training types with a valid internal API key and the JWT token
    Then the response status should be 200

  Scenario: A malformed JWT alone is rejected immediately
    Given a malformed JWT token exists
    When I request the list of training types using only the JWT token
    Then the response status should be 401

  Scenario: A malformed JWT vetoes the request even with a valid internal API key present
    Given a malformed JWT token exists
    When I request the list of training types with a valid internal API key and the JWT token
    Then the response status should be 401

  Scenario: An expired JWT vetoes the request even with a valid internal API key present
    Given an expired JWT token exists for user "some.jwt.user"
    When I request the list of training types with a valid internal API key and the JWT token
    Then the response status should be 401

  Scenario: Documentation endpoints are still gated by the internal API key filter despite being permitAll
    When I request the swagger api docs without any credentials
    Then the response status should be 401

  Scenario: Public trainee registration endpoint is still gated by the internal API key filter despite being permitAll
    When I register a trainee without providing the internal API key
    Then the response status should be 401