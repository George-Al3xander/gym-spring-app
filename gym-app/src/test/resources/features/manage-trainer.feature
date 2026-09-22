Feature: Manage trainer

  Background:
    Given a training type "Cardio" exists
    And a training type "Yoga" exists

  Scenario: Register a new trainer successfully
    When I register a trainer with first name "Nate", last name "Cross", specializing in "Cardio"
    Then the response status should be 200
    And the response should contain generated credentials

  Scenario: Registered trainer profile is retrievable afterwards
    When I register a trainer with first name "Olga", last name "Petrov", specializing in "Yoga"
    Then the response status should be 200
    And I should be able to retrieve the newly registered trainer's profile with first name "Olga" and last name "Petrov"

  Scenario: Reject registration without a first name
    When I attempt to register a trainer without a first name
    Then the response status should be 400
    And the response should contain a validation error for field "firstName"

  Scenario: Reject registration without a specialization
    When I attempt to register a trainer without a specialization
    Then the response status should be 400
    And the response should contain a validation error for field "specializationId"

  Scenario: Registering with a non-existing specialization id returns 404, not a validation error
    When I attempt to register a trainer with a non-existing specialization id
    Then the response status should be 404

  Scenario: Public registration endpoint still requires the internal API key
    When I register a trainer without providing the internal API key
    Then the response status should be 401

  Scenario: Retrieve an existing trainer profile
    Given trainer "Pia" "Kent" specializing in "Cardio" is registered with username "pia.kent"
    When I request the profile for trainer "pia.kent"
    Then the response status should be 200
    And the trainer profile should have first name "Pia" and last name "Kent"
    And the trainer profile should have specialization "Cardio"

  Scenario: Trainer profile includes assigned trainees
    Given trainer "Quin" "Ford" specializing in "Cardio" is registered with username "quin.ford"
    And trainee "Rae" "Simms" is registered with username "rae.simms"
    And a training named "Cardio Session" of type "Cardio" on "2026-08-10T10:00:00" lasting 1800 seconds exists between trainee "rae.simms" and trainer "quin.ford"
    When I request the profile for trainer "quin.ford"
    Then the response status should be 200
    And the trainer profile's trainees list should contain "rae.simms"

  Scenario: Retrieving a non-existing trainer returns 404
    When I request the profile for trainer "ghost.trainer"
    Then the response status should be 404

  Scenario: Retrieving a trainer profile requires authentication
    Given trainer "Sam" "Doyle" specializing in "Yoga" is registered with username "sam.doyle"
    When I request the profile for trainer "sam.doyle" without providing the internal API key
    Then the response status should be 401

  Scenario: Update an existing trainer's profile
    Given trainer "Tara" "Nunez" specializing in "Cardio" is registered with username "tara.nunez"
    When I update trainer "tara.nunez" with first name "Tara", last name "Nunes" and active status "true"
    Then the response status should be 200
    And the trainer profile should have first name "Tara" and last name "Nunes"

  Scenario: Updating a non-existing trainer returns 404
    When I update trainer "ghost.trainer" with first name "X", last name "Y" and active status "true"
    Then the response status should be 404

  Scenario: Reject update without a first name
    Given trainer "Umar" "Bassi" specializing in "Yoga" is registered with username "umar.bassi"
    When I update trainer "umar.bassi" without a first name
    Then the response status should be 400
    And the response should contain a validation error for field "firstName"

  Scenario: Deactivate an active trainer
    Given trainer "Vale" "Ortiz" specializing in "Cardio" is registered with username "vale.ortiz"
    When I set the active status of trainer "vale.ortiz" to "false"
    Then the response status should be 204
    And trainer "vale.ortiz" should be inactive

  Scenario: Reactivate an inactive trainer
    Given trainer "Wade" "Colton" specializing in "Yoga" is registered with username "wade.colton"
    And trainer "wade.colton" is deactivated
    When I set the active status of trainer "wade.colton" to "true"
    Then the response status should be 204
    And trainer "wade.colton" should be active

  Scenario: Activating an already-active trainer is rejected
    Given trainer "Xander" "Poe" specializing in "Cardio" is registered with username "xander.poe"
    When I set the active status of trainer "xander.poe" to "true"
    Then the response status should be 409
    And the response should contain error message "User xander.poe is already active"

  Scenario: Deactivating an already-inactive trainer is rejected
    Given trainer "Yara" "Solis" specializing in "Yoga" is registered with username "yara.solis"
    And trainer "yara.solis" is deactivated
    When I set the active status of trainer "yara.solis" to "false"
    Then the response status should be 409
    And the response should contain error message "User yara.solis is already inactive"

  Scenario: Activating a non-existing trainer returns 404
    When I set the active status of trainer "ghost.trainer" to "true"
    Then the response status should be 404

  Scenario: Retrieve trainer trainings filtered by date range
    Given trainer "Zane" "Hollis" specializing in "Cardio" is registered with username "zane.hollis"
    And trainee "Amy" "Frost" is registered with username "amy.frost"
    And a training named "Early Cardio" of type "Cardio" on "2026-08-01T09:00:00" lasting 1200 seconds exists between trainee "amy.frost" and trainer "zane.hollis"
    And a training named "Late Cardio" of type "Cardio" on "2026-09-15T09:00:00" lasting 1200 seconds exists between trainee "amy.frost" and trainer "zane.hollis"
    When I request trainings for trainer "zane.hollis" from "2026-08-01T00:00:00" to "2026-08-31T23:59:59"
    Then the response status should be 200
    And the trainings response should contain 1 training
    And the trainings response should contain a training named "Early Cardio"

  Scenario: Reject an incomplete trainee name pair filter
    Given trainer "Beau" "Larkin" specializing in "Yoga" is registered with username "beau.larkin"
    When I request trainings for trainer "beau.larkin" filtered by trainee first name "Amy" only
    Then the response status should be 400