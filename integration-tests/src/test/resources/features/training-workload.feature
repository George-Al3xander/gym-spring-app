Feature: Training workload integration

  Background:
    Given the docker environment is up and running
    And a mongo collection "trainer_workloads" exists
    And a trainer is registered with specialization "CARDIO"
    And a trainee is registered

  Scenario: Adding a training updates the trainer's monthly workload
    Given a trainee and trainer exist in Gym
    When I add a 3600 second training for the trainer in March 2025
    Then Gym responds with status 201
    And Trainer Stats records 3600 seconds for that trainer in March 2025

  Scenario: Successfully adding a training publishes workload to Trainer Stats service
    When the trainee books a training with the trainer for 3600 seconds
    Then the training should be created successfully in the Gym service
    And the trainer's workload should eventually be recorded in the Trainer Stats service

  Scenario: Adding training with non-existent trainer fails with 404
    When the trainee books a training with a non-existent trainer username "ghost.trainer"
    Then the request should fail with status 404

  Scenario: Message broker outage triggers circuit breaker fallback without failing the request
    Given the ActiveMQ broker is stopped
    When the trainee books a training with the trainer for 1800 seconds
    Then the training should be created successfully in the Gym service
    But no workload message should ever reach the queue
    And the ActiveMQ broker is restarted
