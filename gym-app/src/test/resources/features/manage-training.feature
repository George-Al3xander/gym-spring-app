Feature: Manage training

  Background:
    Given a training type "Cardio" exists

  Scenario: Add a training successfully
    Given trainer "Nina" "Cole" specializing in "Cardio" is registered with username "nina.cole"
    And trainee "Omar" "Reyes" is registered with username "omar.reyes"
    When I add a training named "Morning Cardio" of type "Cardio" on "2026-08-10T09:00:00" lasting 1800 seconds between trainee "omar.reyes" and trainer "nina.cole"
    Then the response status should be 201
    And trainee "omar.reyes" should have exactly 1 training named "Morning Cardio"

  Scenario: Reject adding a training without a trainee username
    Given trainer "Paul" "Diaz" specializing in "Cardio" is registered with username "paul.diaz"
    When I attempt to add a training without a trainee username for trainer "paul.diaz" of type "Cardio"
    Then the response status should be 400
    And the response should contain a validation error for field "traineeUsername"

  Scenario: Reject adding a training with a non-positive duration
    Given trainer "Quincy" "Ames" specializing in "Cardio" is registered with username "quincy.ames"
    And trainee "Rita" "Solis" is registered with username "rita.solis"
    When I attempt to add a training between trainee "rita.solis" and trainer "quincy.ames" of type "Cardio" with a duration of 0 seconds
    Then the response status should be 400
    And the response should contain a validation error for field "durationSeconds"

  Scenario: Reject adding a training without a training type
    Given trainer "Seth" "Byrne" specializing in "Cardio" is registered with username "seth.byrne"
    And trainee "Tina" "Lowe" is registered with username "tina.lowe"
    When I attempt to add a training between trainee "tina.lowe" and trainer "seth.byrne" without a training type
    Then the response status should be 400
    And the response should contain a validation error for field "trainingTypeId"

  Scenario: Reject adding a training with a non-existing training type
    Given trainer "Seth" "Byrne" specializing in "Cardio" is registered with username "seth.byrne2"
    And trainee "Tina" "Lowe" is registered with username "tina.lowe2"
    When I attempt to add a training between trainee "tina.lowe2" and trainer "seth.byrne2" with a non-existing training type
    Then the response status should be 404

  Scenario: Reject adding a training for a non-existing trainee
    Given trainer "Uri" "Nash" specializing in "Cardio" is registered with username "uri.nash"
    When I attempt to add a training between a non-existing trainee "ghost.trainee" and trainer "uri.nash" of type "Cardio"
    Then the response status should be 404

  Scenario: Reject adding a training for a non-existing trainer
    Given trainee "Vera" "Kohl" is registered with username "vera.kohl"
    When I attempt to add a training between trainee "vera.kohl" and a non-existing trainer "ghost.trainer" of type "Cardio"
    Then the response status should be 404

  Scenario: Adding a training requires authentication
    Given trainer "Will" "Marsh" specializing in "Cardio" is registered with username "will.marsh"
    And trainee "Xia" "Chen" is registered with username "xia.chen"
    When I add a training named "Evening Cardio" of type "Cardio" on "2026-08-10T18:00:00" lasting 1800 seconds between trainee "xia.chen" and trainer "will.marsh" without providing the internal API key
    Then the response status should be 401