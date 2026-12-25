# trainer-stats-app

Workload statistics service. It keeps the total training duration of each trainer, grouped by year and month, in
MongoDB. Workload events arrive from [gym-app](../gym-app/README.md) through ActiveMQ, and the data can also be read and
changed over REST.

- Port: **8082**
- Registers with Eureka as `trainer-stats-app`
- Stack: Spring Boot 4.1.1, Spring Web MVC, Spring Security, Spring Data MongoDB, Spring JMS (ActiveMQ),
  springdoc-openapi, Eureka client
- Uses the [common](../common/README.md) module (`TrainerWorkloadRequest`, JWT and internal API key filters)
- Not routed through the api-gateway

## Data model

MongoDB collection `trainer_workloads`:

```text
TrainerWorkload
├── trainerUsername
├── trainerFirstName, trainerLastName   (text indexed)
├── trainerStatus                       (active flag)
└── years[]
    ├── year
    └── months[]
        ├── month                       (1-12)
        └── trainingSummaryDuration     (seconds)
```

Processing rules (`TrainerWorkloadServiceImpl`):

- Every event refreshes the trainer's first name, last name and active status.
- `ADD` creates the trainer, year or month if missing and adds the duration.
- `DELETE` subtracts the duration. It fails with `IllegalArgumentException` if the trainer, year or month does not
  exist, or if the result would be below zero.

## Messaging

- Queue: `app.trainer-workload.queue-name` (`trainer-workload` in `.env.sample`), consumed by a `@JmsListener`
  (`MessagingConfig.receiveWorkload`).
- Payload: `TrainerWorkloadRequest` from `common` (`correlationId`, `trainerUsername`, `trainerFirstName`,
  `trainerLastName`, `active`, `trainingDate`, `trainingDuration`, `actionType` = `ADD` | `DELETE`) as JSON text. The
  type id property is `_type` and the type id is `trainer.workload`.
- The correlation id from the payload is put into the logging MDC while the message is processed. Failed messages are
  logged and rethrown, so broker redelivery applies.

## REST API

| Method | Path | Description |
|---|---|---|
| POST | `/trainer/workload` | Apply an `ADD` or `DELETE` workload request (body is validated). `200` with empty body, `400` on validation or business-rule failure |
| GET | `/trainer/workload/{username}` | Return the stored `TrainerWorkload` document |

Swagger UI: `/swagger-ui/index.html`, OpenAPI: `/v3/api-docs`.

Errors: `400` (validation, unreadable JSON, `IllegalArgumentException`), `401` (invalid JWT), `500` (anything else).

Note: requesting an unknown trainer with `GET /trainer/workload/{username}` currently ends in the generic handler and
returns `500` rather than `404`.

## Security

Stateless, CSRF disabled. Two filters from `common` run on every request:

1. `JwtRequestFilter` validates a bearer token if one is present (`401` when invalid).
2. `InternalApiKeyFilter` requires the internal API key header (`APP_INTERNAL_KEY_HEADER` / `APP_INTERNAL_KEY_VALUE`);
   requests without it get `401`. This includes Actuator and Swagger URLs, even though they are listed as `permitAll`.

## Configuration

| Variable | Description |
|---|---|
| `APP_MONGO_URI` | Mongo connection string (Compose uses `mongodb://<user>:<password>@mongodb:27017/<db>?authSource=admin`) |
| `APP_JWT_SECRET`, `APP_JWT_EXPIRATION` | JWT settings (Base64 secret shared with the other services) |
| `APP_INTERNAL_KEY_HEADER`, `APP_INTERNAL_KEY_VALUE` | Internal API key |
| `APP_CORRELATION_ID_HEADER` | Correlation id header name (default `X-Correlation-Id`) |
| `APP_TRAINER_WORKLOAD_QUEUE_NAME` | Queue to consume |
| `SPRING_ACTIVEMQ_BROKER_URL`, `SPRING_ACTIVEMQ_USER`, `SPRING_ACTIVEMQ_PASSWORD` | Broker connection |
| `LOGGING_LEVEL_ROOT`, `LOGGING_FILE_NAME`, `LOGGING_PATTERN_CONSOLE`, `LOGGING_PATTERN_FILE` | Logging |

Actuator exposes `health`, `info` and `prometheus`. The Eureka URL defaults to `http://eureka-server:8761/eureka/`
(override with `EUREKA_CLIENT_SERVICEURL_DEFAULTZONE` outside Docker).

## Packages (`io.github.George_Al3xander`)

`config` (security, messaging, Swagger, AOP), `controller` (`TrainerController`), `service`, `service/impl`,
`repository` (`TrainerWorkloadRepository`), `model` (`TrainerWorkload`, `YearWorkload`, `MonthWorkload`), `filter`
(`CorrelationIdFilter`), `exception` (`GlobalExceptionHandler`).

## Build and run

```bash
mvn -pl trainer-stats-app -am clean package
mvn -pl trainer-stats-app spring-boot:run   # needs MongoDB, ActiveMQ and the variables above
```

The Dockerfile copies `target/*.jar`, so build before `docker compose build`. See the [root README](../README.md) for
the full stack.

## Testing

```bash
mvn -pl trainer-stats-app -am test
```

| Type | Details |
|---|---|
| Context test | `TrainerStatsApplicationTests` |
| Controller | `TrainerControllerTest` (standalone MockMvc, Mockito) |
| Service + persistence | `TrainerWorkloadServiceImplIT` (`@DataMongoTest` with embedded Mongo, Flapdoodle) |
| Cucumber | `add-workload.feature`, `delete-workload.feature`, `auth.feature`; `@SpringBootTest` with MockMvc, profile `cucumber`, in-VM ActiveMQ |
