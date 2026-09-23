Feature: Manage training types

  Scenario: Retrieve all training types
    Given a training type "Cardio" exists
    And a training type "Yoga" exists
    When I request the list of training types
    Then the response status should be 200
    And the training types response should contain 2 training types
    And the training types response should contain a training type named "Cardio"
    And the training types response should contain a training type named "Yoga"

  Scenario: Retrieve training types when none exist
    When I request the list of training types
    Then the response status should be 200
    And the training types response should contain 0 training types

  Scenario: Retrieving training types requires authentication
    When I request the list of training types without providing the internal API key
    Then the response status should be 401