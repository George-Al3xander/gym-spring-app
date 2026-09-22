Feature: Manage trainee

  Background:
    Given a training type "Cardio" exists
    And a training type "Yoga" exists

  Scenario: Register a new trainee successfully
    When I register a trainee with first name "Alice", last name "Walker", date of birth "1995-03-10" and address "123 Main St"
    Then the response status should be 200
    And the response should contain generated credentials

  Scenario: Registered trainee profile is retrievable afterwards
    When I register a trainee with first name "Bob", last name "Stone", date of birth "1990-01-01" and address "42 Oak Ave"
    Then the response status should be 200
    And I should be able to retrieve the newly registered trainee's profile with first name "Bob" and last name "Stone"

  Scenario: Reject registration without a first name
    When I attempt to register a trainee without a first name
    Then the response status should be 400
    And the response should contain a validation error for field "firstName"

  Scenario: Public registration endpoint still requires the internal API key
    When I register a trainee without providing the internal API key
    Then the response status should be 401

  Scenario: Retrieve an existing trainee profile
    Given trainee "Carol" "Jones" is registered with username "carol.jones"
    When I request the profile for trainee "carol.jones"
    Then the response status should be 200
    And the trainee profile should have first name "Carol" and last name "Jones"

  Scenario: Retrieving a non-existing trainee returns 404
    When I request the profile for trainee "ghost.trainee"
    Then the response status should be 404

  Scenario: Retrieving a trainee profile requires authentication
    Given trainee "Dana" "Reed" is registered with username "dana.reed"
    When I request the profile for trainee "dana.reed" without providing the internal API key
    Then the response status should be 401

  Scenario: Update an existing trainee's profile
    Given trainee "Evan" "Brooks" is registered with username "evan.brooks"
    When I update trainee "evan.brooks" with first name "Evan", last name "Brooksy" and active status "true"
    Then the response status should be 200
    And the trainee profile should have first name "Evan" and last name "Brooksy"

  Scenario: Updating a non-existing trainee returns 404
    When I update trainee "ghost.trainee" with first name "X", last name "Y" and active status "true"
    Then the response status should be 404

  Scenario: Reject update without a first name
    Given trainee "Fay" "Nolan" is registered with username "fay.nolan"
    When I update trainee "fay.nolan" without a first name
    Then the response status should be 400
    And the response should contain a validation error for field "firstName"

  Scenario: Delete an existing trainee with no trainings
    Given trainee "Gina" "Ortiz" is registered with username "gina.ortiz"
    When I delete trainee "gina.ortiz"
    Then the response status should be 204
    And trainee "gina.ortiz" should no longer exist

  Scenario: Deleting a trainee with existing trainings is rejected
    Given trainer "Hank" "Reed" specializing in "Cardio" is registered with username "hank.reed"
    And trainee "Ivy" "Sole" is registered with username "ivy.sole"
    And a training named "Morning Cardio" of type "Cardio" on "2026-08-10T10:00:00" lasting 1800 seconds exists between trainee "ivy.sole" and trainer "hank.reed"
    When I delete trainee "ivy.sole"
    Then the response status should be 409

  Scenario: Deleting a non-existing trainee returns 404
    When I delete trainee "ghost.trainee"
    Then the response status should be 404

  Scenario: Deactivate an active trainee
    Given trainee "Jack" "Miles" is registered with username "jack.miles"
    When I set the active status of trainee "jack.miles" to "false"
    Then the response status should be 204
    And trainee "jack.miles" should be inactive

  Scenario: Reactivate an inactive trainee
    Given trainee "Kara" "Snow" is registered with username "kara.snow"
    And trainee "kara.snow" is deactivated
    When I set the active status of trainee "kara.snow" to "true"
    Then the response status should be 204
    And trainee "kara.snow" should be active

  Scenario: Activating an already-active trainee is rejected
    Given trainee "Liam" "Pratt" is registered with username "liam.pratt"
    When I set the active status of trainee "liam.pratt" to "true"
    Then the response status should be 409
    And the response should contain error message "User liam.pratt is already active"

  Scenario: Deactivating an already-inactive trainee is rejected
    Given trainee "Mona" "Diaz" is registered with username "mona.diaz"
    And trainee "mona.diaz" is deactivated
    When I set the active status of trainee "mona.diaz" to "false"
    Then the response status should be 409
    And the response should contain error message "User mona.diaz is already inactive"

  Scenario: Activating a non-existing trainee returns 404
    When I set the active status of trainee "ghost.trainee" to "true"
    Then the response status should be 404

  Scenario: Unassigned trainers list excludes assigned and inactive trainers
    Given trainer "Nora" "Blake" specializing in "Cardio" is registered with username "nora.blake"
    And trainer "Omar" "Fisk" specializing in "Yoga" is registered with username "omar.fisk"
    And trainer "Pia" "Grant" specializing in "Yoga" is registered with username "pia.grant"
    And trainer "pia.grant" is deactivated
    And trainee "Quinn" "Hale" is registered with username "quinn.hale"
    And a training named "Cardio Session" of type "Cardio" on "2026-08-10T10:00:00" lasting 1800 seconds exists between trainee "quinn.hale" and trainer "nora.blake"
    When I request unassigned trainers for trainee "quinn.hale"
    Then the response status should be 200
    And the returned trainers list should contain trainer "omar.fisk"
    And the returned trainers list should not contain trainer "nora.blake"
    And the returned trainers list should not contain trainer "pia.grant"

  Scenario: Removing a trainer from the list deletes the trainings and excludes them from the trainer list
    Given trainer "Ryan" "Cole" specializing in "Cardio" is registered with username "ryan.cole"
    And trainer "Sara" "Doyle" specializing in "Yoga" is registered with username "sara.doyle"
    And trainee "Theo" "Voss" is registered with username "theo.voss"
    And a training named "Cardio Blast" of type "Cardio" on "2026-08-10T10:00:00" lasting 1800 seconds exists between trainee "theo.voss" and trainer "ryan.cole"
    And a training named "Yoga Flow" of type "Yoga" on "2026-08-11T10:00:00" lasting 1800 seconds exists between trainee "theo.voss" and trainer "sara.doyle"
    When I keep trainers "ryan.cole" from trainee "theo.voss"'s trainer list
    Then the response status should be 200
    And the returned trainers list should contain trainer "ryan.cole"
    And the returned trainers list should not contain trainer "sara.doyle"

  Scenario: Reject an empty trainer list on removal
    Given trainee "Uma" "Reyes" is registered with username "uma.reyes"
    When I attempt to remove an empty trainer list from trainee "uma.reyes"
    Then the response status should be 400

  Scenario: Retrieve trainee trainings filtered by date range
    Given trainer "Vince" "Trent" specializing in "Cardio" is registered with username "vince.trent"
    And trainee "Wendy" "Ash" is registered with username "wendy.ash"
    And a training named "Early Cardio" of type "Cardio" on "2026-08-01T09:00:00" lasting 1200 seconds exists between trainee "wendy.ash" and trainer "vince.trent"
    And a training named "Late Cardio" of type "Cardio" on "2026-09-15T09:00:00" lasting 1200 seconds exists between trainee "wendy.ash" and trainer "vince.trent"
    When I request trainings for trainee "wendy.ash" from "2026-08-01T00:00:00" to "2026-08-31T23:59:59"
    Then the response status should be 200
    And the trainings response should contain 1 training
    And the trainings response should contain a training named "Early Cardio"

  Scenario: Reject an incomplete trainer name pair filter
    Given trainee "Xena" "Ford" is registered with username "xena.ford"
    When I request trainings for trainee "xena.ford" filtered by trainer first name "Vince" only
    Then the response status should be 400