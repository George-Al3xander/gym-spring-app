# gym-app

Core domain service of the Gym CRM system. It manages trainees, trainers, trainings and training types, persists them in
a relational database and publishes trainer workload events to ActiveMQ for `trainer-stats-app`.

- Port: **8081**
- Registers with Eureka as `gym-app`
- Reached through the [api-gateway](../api-gateway/README.md) (`/api/**` is routed to `lb://gym-app`)
- Stack: Spring Boot 4.1.1, Java 21, Spring Web MVC, Spring Security, Spring Data JPA (Hibernate), Flyway, Spring JMS
  (ActiveMQ), Resilience4j, MapStruct, springdoc-openapi, Micrometer/Prometheus

> **Authentication is not handled here.** Login, logout, password change, token persistence and brute-force protection
> live in the [api-gateway](../api-gateway/README.md). `gym-app` only validates the JWT and the internal API key.

## Architecture

```text
Controller → GymFacade → Service → DAO (EntityManager) → Database
                            │
                            └→ TrainerWorkloadPublisher → ActiveMQ "trainer-workload"
```

- Controllers return DTOs and delegate to `GymFacade`.
- MapStruct mappers convert between entities and DTOs.
- DAOs are plain `EntityManager` implementations (no Spring Data repositories).
- Request validation uses Jakarta Validation, including custom annotations for date ranges.
- Cross-cutting concerns: `ExceptionLoggingAspect` (AOP), `RestLoggingInterceptor`, correlation id and transaction id
  filters.

### Packages (`io.github.George_Al3xander`)

| Package | Content |
|---|---|
| `actuator` | Custom health indicators: database, training types, username generation |
| `aspect` | Exception logging aspect for service classes |
| `auth` | `UsernameAuthorizationInterceptor`, `BearerTokenPropagationInterceptor` |
| `client` | `TrainerStatsClient` (Feign) and `CorrelationInterceptor` |
| `config` | Main, messaging, metrics, Swagger, web (API versioning, CORS) and security configuration |
| `controller` | Trainee, Trainer, Training and TrainingType REST controllers |
| `dao`, `dao/impl` | DAO interfaces and `EntityManager` implementations |
| `dto` | Request/response DTOs (`trainee`, `trainer`, `training`, `user`, `filter`) |
| `exception` | `GlobalExceptionHandler` |
| `facade`, `facade/impl` | `GymFacade` and its implementation |
| `filter` | `CorrelationIdFilter`, `TransactionIdFilter` |
| `logging` | `RestLoggingInterceptor` |
| `mapper` | MapStruct mappers |
| `model` | JPA entities |
| `service`, `service/impl` | Business services, `TrainerWorkloadPublisher`, `UsernameGenerator` |
| `util` | `PasswordGenerator` |
| `validation` | Custom validation annotations (`ChronologicalDates`, `CompleteOptionalPair`) |

JWT utilities, the internal API key filter, the JWT filter and shared DTOs/exceptions come from the
[common](../common/README.md) module.

## REST API

All endpoints are served under `/api/v{version}/`. The supported versions are `1.0` and `2.0` (the default is `1.0`);
the version is a path segment, for example `/api/v1/trainees`. Bodies are JSON. Interactive documentation is available
at `/swagger-ui/index.html` and the OpenAPI document at `/v3/api-docs`.

| Method | Path | Auth | Description |
|---|---|---|---|
| POST | `/trainees` | public | Register a trainee. Returns generated credentials |
| GET | `/trainees/{username}` | JWT | Trainee profile |
| PUT | `/trainees/{username}` | JWT | Update trainee profile |
| DELETE | `/trainees/{username}` | JWT | Delete trainee (204) |
| GET | `/trainees/{username}/unassigned-trainers` | JWT | Active trainers not assigned to the trainee |
| GET | `/trainees/{username}/trainings` | JWT | Trainee trainings, filtered by optional criteria |
| PUT | `/trainees/{username}/trainers` | JWT | Replace the trainee's trainer list |
| PATCH | `/trainees/{username}/activate` | JWT | Activate or deactivate the trainee (204) |
| POST | `/trainers` | public | Register a trainer. Returns generated credentials |
| GET | `/trainers/{username}` | JWT | Trainer profile |
| PUT | `/trainers/{username}` | JWT | Update trainer profile |
| GET | `/trainers/{username}/trainings` | JWT | Trainer trainings, filtered by optional criteria |
| PATCH | `/trainers/{username}/activate` | JWT | Activate or deactivate the trainer (204) |
| POST | `/trainings` | JWT | Add a training (201) and publish a workload event |
| GET | `/training-types` | JWT | List training types |

Training lists accept optional filters (date range, trainee/trainer names, training type) through the `TrainingFilter`
DTO.

Errors are returned by `GlobalExceptionHandler`: 400 (validation, unreadable JSON), 401 (bad credentials), 404 (entity
not found), 409 (entity in use, activation state conflict), 500 (anything else).

### Business rules

- Usernames are generated as `firstName.lastName`; duplicates get a numeric suffix (`john.doe`, `john.doe1`, ...).
- Passwords are generated randomly, 10 characters long, and stored as BCrypt hashes.
- Training types are seeded by Flyway: `CARDIO`, `STRENGTH`, `FLEXIBILITY`, `HIIT`.

## Security

The service is stateless (no HTTP session, CSRF disabled). Every request passes two filters from `common`, in this
order:

1. `JwtRequestFilter` validates a `Authorization: Bearer <token>` header if present (signature and expiry). An invalid
   token gives `401`. The token is **not** checked against the database and there is no revocation check here.
2. `InternalApiKeyFilter` requires the internal API key header (default `X-Internal-Api-Key`) to match
   `app.internal-key.value`; otherwise the response is `401`. This applies to all paths, including Actuator and
   Swagger, so direct calls must send the header.

`permitAll` is configured for `/actuator/**`, Swagger/OpenAPI resources and `POST /api/*/trainees` and
`POST /api/*/trainers` (registration). All other requests must be authenticated.

`UsernameAuthorizationInterceptor` compares the `{username}` path variable with the JWT subject on trainee and trainer
resources and returns `403` on a mismatch (counted by the Micrometer counter
`api_username_authorization_forbidden_requests`). CORS origins are set with `app.cors.allowed-origins`.

## Messaging and resilience

- When a training is added, `TrainerWorkloadPublisherImpl` sends a `TrainerWorkloadRequest` (action `ADD`) as a JSON text
  message to the queue named by `app.trainer-workload.queue-name` (default `trainer-workload`). The message type id is
  `trainer.workload` and the correlation id is carried in the payload.
- The publish call is wrapped in the Resilience4j circuit breaker `addTraining`. If the broker is unavailable the
  fallback only logs a warning, so the HTTP request still succeeds and the workload is not recorded.
- ActiveMQ redelivery: 3 retries with exponential back-off (1 s initial delay). A listener on `ActiveMQ.DLQ` logs dead
  letters.
- Only `ADD` events are published; deleting trainings or trainees does not send `DELETE` events.
- `TrainerStatsClient` (OpenFeign, `trainer-stats-app`, `POST trainer/workload`) is defined together with interceptors
  for correlation id and bearer token propagation, but the facade does not call it.

## Persistence

- JPA entities: `User` (base, joined inheritance, table `users`), `Trainee`, `Trainer` (with a `TrainingType`
  specialization), `Training` (trainee, trainer, name, type, date, `durationSeconds`) and `TrainingType`.
- Flyway migrations (`src/main/resources/db/migration`), with Hibernate `ddl-auto=none`:

  | Migration | Content |
  |---|---|
  | `V1__create_tables.sql` | `users`, `trainees`, `trainers`, `training_types`, `trainings`; seeds the four training types |
  | `V2__create_tokens_table.sql` | `tokens` table (foreign key to `users`). Used by the api-gateway, `gym-app` has no `Token` entity |

## Profiles and configuration

`dev` is the default profile (`spring.profiles.default=dev`).

| Profile | Database | Actuator |
|---|---|---|
| `dev` | H2 in memory (`jdbc:h2:mem:store`) | all endpoints, health details shown |
| `prod` | MySQL via `DB_*` variables | `health`, `info`, `prometheus` |

| Property | Environment variable | Notes |
|---|---|---|
| `spring.datasource.url/username/password/driver-class-name` | `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `DB_DRIVER_CLASS_NAME` | `prod` profile |
| `app.jwt.secret` | `APP_JWT_SECRET` | Base64-encoded HMAC secret, shared with the gateway |
| `app.jwt.expiration` | `APP_JWT_EXPIRATION` | `dev` uses `1h` |
| `app.cors.allowed-origins` | `APP_CORS_ALLOWED_ORIGINS` | |
| `app.internal-key.header` / `.value` | `APP_INTERNAL_KEY_HEADER`, `APP_INTERNAL_KEY_VALUE` | |
| `app.correlation-id.header` | `APP_CORRELATION_ID_HEADER` | |
| `app.trainer-workload.queue-name` | `APP_TRAINER_WORKLOAD_QUEUE_NAME` | |
| `spring.activemq.broker-url`, `.user`, `.password` | `SPRING_ACTIVEMQ_BROKER_URL`, `SPRING_ACTIVEMQ_USER`, `SPRING_ACTIVEMQ_PASSWORD` | Required, also in `dev` |
| `logging.*` | `LOGGING_LEVEL_ROOT`, `LOGGING_FILE_NAME`, `LOGGING_PATTERN_CONSOLE`, `LOGGING_PATTERN_FILE` | |

## Observability

- Correlation id: `CorrelationIdFilter` reads (or generates) the id from `app.correlation-id.header`, puts it in the
  MDC and echoes it in the response.
- Transaction id: `TransactionIdFilter` generates a per-request UUID (MDC key `transactionId`, response header
  `X-Transaction-ID`).
- Health indicators: database, training types (expects the four seeded types) and username generation.
- Metrics: Micrometer with the Prometheus registry at `/actuator/prometheus`, a gauge for the number of training types
  (`api_training_types_total`) and timed methods.

## Build and run

From the repository root:

```bash
# build (also builds the common module)
mvn -pl gym-app -am clean package

# run with the dev profile (H2); the broker URL is required
SPRING_ACTIVEMQ_BROKER_URL=tcp://localhost:61616 \
APP_JWT_SECRET=<base64-secret> APP_JWT_EXPIRATION=1h \
APP_INTERNAL_KEY_HEADER=X-Internal-Api-Key APP_INTERNAL_KEY_VALUE=<key> \
APP_CORRELATION_ID_HEADER=X-Correlation-Id APP_TRAINER_WORKLOAD_QUEUE_NAME=trainer-workload \
EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://localhost:8761/eureka/ \
mvn -pl gym-app spring-boot:run
```

Docker: build the jar first (the Dockerfile copies `target/*.jar` and extracts the layered jar), then use the root
`docker-compose.yaml`, which starts `gym-app` with `SPRING_PROFILES_ACTIVE=prod` once MySQL is healthy. See the
[root README](../README.md).

## Testing

```bash
mvn -pl gym-app -am test
```

| Type | Location / naming | Notes |
|---|---|---|
| Controller tests | `controller/*ControllerTest` | Standalone MockMvc with Mockito |
| Service and facade unit tests | `service/*ServiceImplTest`, `facade/GymFacadeImplTest`, `util/PasswordGeneratorTest` | Mockito |
| DAO and service integration tests | `dao/impl/*DaoImplIT`, `UsernameGeneratorIT` | `@DataJpaTest` on H2 |
| Cucumber | `cucumber/` and `src/test/resources/features` | Features: `auth`, `manage-trainee`, `manage-trainer`, `manage-training`, `manage-training-type` (66 scenarios). `@SpringBootTest` with MockMvc, profile `cucumber`, in-VM ActiveMQ and a mocked workload publisher |

End-to-end tests across services are in [integration-tests](../integration-tests/README.md).
