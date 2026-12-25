# integration-tests

End-to-end tests for the training workload flow: a training created in [gym-app](../gym-app/README.md) must end up as a
monthly workload in [trainer-stats-app](../trainer-stats-app/README.md) through ActiveMQ.

Stack: Cucumber (JUnit Platform suite), Testcontainers, REST Assured, Awaitility.

## What it covers

Feature: `src/test/resources/features/training-workload.feature`

| Scenario | Expectation |
|---|---|
| Adding a training updates the trainer's monthly workload | `201`, and 3600 seconds are recorded for the training month |
| A successful add publishes the workload to trainer stats | The workload eventually appears in MongoDB |
| Adding a training for a non-existent trainer | `404` |
| Message broker outage | The ActiveMQ container is stopped; the circuit breaker fallback keeps the request successful (`201`) and nothing is recorded; the broker is restarted afterwards |

## How it works

`support/IntegrationEnvironment` prepares everything once for the whole run (Cucumber `@BeforeAll` / `@AfterAll`):

- Starts Testcontainers: MySQL 8.2, ActiveMQ Classic 6.1.6 and MongoDB 7.0.
- Starts the real, already built `gym-app/target/gym-app.jar` (port **18081**) and
  `trainer-stats-app/target/trainer-stats-app.jar` (port **18082**) as child processes, with Eureka disabled and a fixed
  JWT secret, internal API key (`integration-test-key`), correlation id header and the `trainer-workload` queue.
- Waits for `/actuator/health` of the services and writes their logs to
  `integration-tests/target/*-integration.log`.

`steps/TrainingWorkloadSteps` seeds users, trainers, trainees and training types straight into MySQL, calls
`POST /api/v1/trainings` on gym-app, and asserts the `trainer_workloads` collection in MongoDB (database
`trainer_stats`) with Awaitility.

The api-gateway and Eureka server are **not** part of this suite; requests go directly to `gym-app`.

## Running

Requirements: a running Docker daemon, `java` on the `PATH`, and the service jars built beforehand.

```bash
# from the repository root
mvn clean verify
```

All configuration is set in code, so no environment variables are needed. The log files of the started services are
useful when a scenario fails.
