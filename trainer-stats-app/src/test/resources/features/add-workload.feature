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

  Scenario: Accumulate multiple additions within the same month
    Given trainer "accumulate.user" has no workload for 06/2024
    When I add a workload of 1000 seconds for trainer "accumulate.user" in 06/2024
    And I add a workload of 2000 seconds for trainer "accumulate.user" in 06/2024
    Then the workload for trainer "accumulate.user" should be 3000 seconds in 06/2024
    And the response status should be 200

  Scenario: Workloads are tracked independently across different months
    Given trainer "multi.month" has a workload of 2000 seconds for 03/2024
    And trainer "multi.month" has a workload of 3000 seconds for 04/2024
    When I add a workload of 1000 seconds for trainer "multi.month" in 04/2024
    Then the workload for trainer "multi.month" should be 2000 seconds in 03/2024
    And the workload for trainer "multi.month" should be 4000 seconds in 04/2024
    And the response status should be 200

  Scenario: Reject a negative workload duration
    Given trainer "invalid.duration" has no workload for 05/2024
    When I add a workload of -500 seconds for trainer "invalid.duration" in 05/2024
    Then the response status should be 400
    And trainer "invalid.duration" should have no workload for 05/2024

  Scenario: Reject a zero workload duration
    Given trainer "zero.duration" has no workload for 05/2024
    When I add a workload of 0 seconds for trainer "zero.duration" in 05/2024
    Then the response status should be 400
    And trainer "zero.duration" should have no workload for 05/2024

  Scenario: Reject a request with a blank username
    When I add a workload of 1000 seconds for trainer "" in 04/2024
    Then the response status should be 400

  Scenario: Reject request without authentication
    When I add a workload of 1000 seconds for trainer "unauth.user" in 04/2024 without authentication
    Then the response status should be 401
    And trainer "unauth.user" should have no workload for 04/2024