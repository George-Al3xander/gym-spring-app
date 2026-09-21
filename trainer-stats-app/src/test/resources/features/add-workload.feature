Feature: Add workload

  Scenario: Add a first workload
    Given trainer "john.doe" has no workload for 04/2024
    When I add a workload of 1000 seconds for trainer "john.doe" in 04/2024
    Then the workload for trainer "john.doe" should be 1000 seconds in 04/2024
    And the response status should be 200

  Scenario: Add a subsequent workload
    Given trainer "jane.doe" has a workload of 5000 seconds for 04/2024
    When I add a workload of 5000 seconds for trainer "jane.doe" in 04/2024
    Then the workload for trainer "jane.doe" should be 10000 seconds in 04/2024
    And the response status should be 200
