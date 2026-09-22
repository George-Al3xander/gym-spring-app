Feature: Delete workload

  Scenario: Delete part of an existing workload
    Given trainer "john.doe" has a workload of 10 seconds for 08/2026
    When I delete a workload of 4 seconds for trainer "john.doe" in 08/2026
    Then the workload for trainer "john.doe" should be 6 seconds in 08/2026
    And the response status should be 200

  Scenario: Delete the entire workload for a month
    Given trainer "john.doe" has a workload of 10 seconds for 08/2026
    When I delete a workload of 10 seconds for trainer "john.doe" in 08/2026
    Then the workload for trainer "john.doe" should be 0 seconds in 08/2026
    And the response status should be 200

  Scenario: Reject deleting more duration than currently recorded
    Given trainer "john.doe" has a workload of 5 seconds for 08/2026
    When I delete a workload of 6 seconds for trainer "john.doe" in 08/2026
    Then the response status should be 400
    And the response should contain error message "Cannot delete more training duration than currently recorded"
    And the workload for trainer "john.doe" should be 5 seconds in 08/2026

  Scenario: Reject deleting workload for a trainer that does not exist
    Given trainer "ghost.trainer" has no workload for 08/2026
    When I delete a workload of 5 seconds for trainer "ghost.trainer" in 08/2026
    Then the response status should be 400
    And the response should contain error message "Cannot delete training for a trainer that does not exist"

  Scenario: Reject deleting workload for a year that does not exist
    Given trainer "john.doe" has a workload of 5 seconds for 08/2026
    When I delete a workload of 5 seconds for trainer "john.doe" in 08/2027
    Then the response status should be 400
    And the response should contain error message "Cannot delete training for a year that does not exist"
    And the workload for trainer "john.doe" should be 5 seconds in 08/2026

  Scenario: Reject deleting workload for a month that does not exist
    Given trainer "john.doe" has a workload of 5 seconds for 08/2026
    When I delete a workload of 5 seconds for trainer "john.doe" in 09/2026
    Then the response status should be 400
    And the response should contain error message "Cannot delete training for a month that does not exist"
    And the workload for trainer "john.doe" should be 5 seconds in 08/2026

  Scenario: Reject deleting workload with a non-positive duration
    Given trainer "john.doe" has a workload of 5 seconds for 08/2026
    When I delete a workload of 0 seconds for trainer "john.doe" in 08/2026
    Then the response status should be 400
    And the workload for trainer "john.doe" should be 5 seconds in 08/2026

  Scenario: Reject deleting workload without authentication
    Given trainer "john.doe" has a workload of 5 seconds for 08/2026
    When I delete a workload of 5 seconds for trainer "john.doe" in 08/2026 without authentication
    Then the response status should be 401
    And the workload for trainer "john.doe" should be 5 seconds in 08/2026