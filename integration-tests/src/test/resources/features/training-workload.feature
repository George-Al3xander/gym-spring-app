Feature: Training workload integration

  Background:
    Given the docker environment is up and running
    And a mongo collection "trainer_workloads" exists and is empty
    And a trainer "john.doe" is registered with specialization "CARDIO"
    And a trainee "jane.doe" is registered

  Scenario: Adding a training updates the trainer's monthly workload
    When the trainee "jane.doe" books a training with the trainer "john.doe" for 3600 seconds
    Then Gym responds with status 201
    And Trainer Stats records 3600 seconds for trainer "john.doe" in March 2025

  Scenario: Successfully adding a training publishes workload to Trainer Stats service
    When the trainee "jane.doe" books a training with the trainer "john.doe" for 3600 seconds
    Then the training should be created successfully in the Gym service
    And the trainer's "john.doe" workload of 3600 seconds should eventually be recorded in the Trainer Stats service

  Scenario: Adding training with non-existent trainer fails with 404
    When the trainee "jane.doe" books a training with a non-existent trainer "ghost.trainer"
    Then the request should fail with status 404

  Scenario: Message broker outage triggers circuit breaker fallback without failing the request
    Given the ActiveMQ broker is stopped
    When the trainee "jane.doe" books a training with the trainer "john.doe" for 1800 seconds
    Then the training should be created successfully in the Gym service
    But no workload for trainer "john.doe" should be recorded in Trainer Stats
    And the ActiveMQ broker is restarted