# Gym CRM - Microservices

A Gym CRM system built as a set of Spring Boot microservices. It manages trainees, trainers and training sessions, and
keeps per-trainer monthly workload statistics.

- Java 21, Spring Boot 4.1.1, Spring Cloud 2025.1.2
- Multi-module Maven build (parent artifact `io.github.George_Al3xander:gym-application:1.0.0`)
- Docker Compose setup with MySQL, MongoDB, ActiveMQ, Prometheus and Grafana

## Modules

| Module | Port | Description | Docs |
|---|---|---|---|
| [`api-gateway`](api-gateway/README.md) | 8080 | Single entry point. Issues and validates JWTs, adds the internal API key, routes `/api/**` to gym-app | [README](api-gateway/README.md) |
| [`gym-app`](gym-app/README.md) | 8081 | Core domain service for trainees, trainers, trainings and training types (MySQL). Publishes workload events | [README](gym-app/README.md) |
| [`trainer-stats-app`](trainer-stats-app/README.md) | 8082 | Consumes workload events and stores monthly training duration per trainer (MongoDB) | [README](trainer-stats-app/README.md) |
| [`eureka-server`](eureka-server/README.md) | 8761 | Service discovery | [README](eureka-server/README.md) |
| [`common`](common/README.md) | - | Shared library: JWT utilities, filters, DTOs, exceptions | [README](common/README.md) |
| [`integration-tests`](integration-tests/README.md) | - | Cucumber + Testcontainers end-to-end tests | [README](integration-tests/README.md) |

## Architecture

```text
                   Client
                     │
                     ▼
          ┌────────────────────┐        ┌───────────────┐
          │    api-gateway     │◄──────►│ eureka-server │
          │       :8080        │        │     :8761     │
          │ /auth/* (JWT)      │        └───────────────┘
          │ /api/** → gym-app  │               ▲
          └─────────┬──────────┘               │ register / lookup
                    │ + X-Internal-Api-Key     │
                    ▼                          │
          ┌────────────────────┐               │
          │      gym-app       │───────────────┘
          │       :8081        │
          └───┬────────────┬───┘
              │            │ JMS queue "trainer-workload"
              ▼            ▼
           MySQL       ActiveMQ
                           │
                           ▼
                 ┌────────────────────┐
                 │  trainer-stats-app │
                 │       :8082        │
                 └─────────┬──────────┘
                           ▼
                        MongoDB
```

### Request flow

1. A client logs in with `POST /auth/login` on the gateway and receives a JWT.
2. The client calls `/api/v1/...` on the gateway with `Authorization: Bearer <token>`.
3. The gateway validates the token (signature, expiry, and that it has not been revoked), adds the internal API key
   header and forwards the request to `gym-app` (resolved through Eureka).
4. `gym-app` checks the internal API key and the JWT, runs the business logic against MySQL, and when a training is
   added it publishes a workload event to the `trainer-workload` ActiveMQ queue.
5. `trainer-stats-app` consumes the event and updates the trainer's monthly workload in MongoDB.

### Shared contracts

- **JWT**: HS256, signed with the Base64-encoded `APP_JWT_SECRET` shared by all services.
- **Internal API key**: header `X-Internal-Api-Key` (configurable). The gateway adds it to proxied requests, and
  `gym-app` and `trainer-stats-app` reject requests without it.
- **Correlation id**: header `X-Correlation-Id` (configurable). Handled by `gym-app` and `trainer-stats-app` and copied
  into the JMS message.
- **Database schema**: the gateway and `gym-app` share the same MySQL schema. Flyway migrations live in `gym-app`.

## Tech stack

Spring Web MVC, Spring Security, Spring Data JPA / Hibernate, Flyway, Spring Data MongoDB, Spring JMS (ActiveMQ),
Spring Cloud Gateway (WebMVC), Netflix Eureka, OpenFeign, Resilience4j, MapStruct, Lombok, springdoc-openapi (Swagger
UI), Micrometer + Prometheus, JJWT, JUnit 5, Mockito, Cucumber, Testcontainers.

## Getting started

### Prerequisites

- JDK 21
- Docker and Docker Compose
- Maven (each module also ships a wrapper, but the root build uses the system Maven)

### Run everything with Docker Compose

1. Create the environment file from the sample and adjust the values:

   ```bash
   cp .env.sample .env
   ```

   At minimum set a real `APP_JWT_SECRET` (Base64 encoded), `APP_INTERNAL_KEY_VALUE`, the database credentials and
   `ACTIVEMQ_BROKER_URL`.

   Note: `.env.sample` uses an in-memory H2 URL (`DB_URL=jdbc:h2:mem:testdb`). For the Compose stack point `DB_URL` at
   the `mysql` service, for example `jdbc:mysql://mysql:3306/<DB_NAME>` with `DB_DRIVER_CLASS_NAME=com.mysql.cj.jdbc.Driver`.
   The gateway and `gym-app` must use the same database. Point `ACTIVEMQ_BROKER_URL` at the broker, for example
   `tcp://activemq:61616`.

2. Build the jars. The Dockerfiles copy `target/*.jar`, so the build must run first:

   ```bash
   mvn clean package -DskipTests
   ```

3. Start the stack:

   ```bash
   docker compose up --build
   ```

### Ports

| Service | URL / host port |
|---|---|
| api-gateway | http://localhost:8080 |
| gym-app | http://localhost:8081 |
| trainer-stats-app | http://localhost:8082 |
| eureka-server | http://localhost:8761 |
| MySQL | 3306 |
| MongoDB | 27070 (container 27017) |
| ActiveMQ | 8161 (mapped to container port 61616) |
| Prometheus | http://localhost:9090 |
| Grafana | http://localhost:3000 |

### Environment variables

The full list is in [`.env.sample`](.env.sample). The main groups are:

| Group | Variables |
|---|---|
| Relational DB | `DB_NAME`, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `DB_ROOT_PASSWORD`, `DB_DRIVER_CLASS_NAME` |
| MongoDB | `MONGO_INITDB_ROOT_USERNAME`, `MONGO_INITDB_ROOT_PASSWORD`, `MONGO_INITDB_DATABASE` |
| Security | `APP_JWT_SECRET`, `APP_JWT_EXPIRATION`, `APP_INTERNAL_KEY_HEADER`, `APP_INTERNAL_KEY_VALUE` |
| Messaging | `ACTIVEMQ_BROKER_URL`, `ACTIVEMQ_USER`, `ACTIVEMQ_PASSWORD`, `APP_TRAINER_WORKLOAD_QUEUE_NAME` |
| Logging | `LOGGING_LEVEL_ROOT`, `LOGGING_FILE_NAME`, `LOGGING_PATTERN_CONSOLE`, `LOGGING_PATTERN_FILE`, `APP_CORRELATION_ID_HEADER` |
| Grafana | `GF_SECURITY_ADMIN_PASSWORD`, `GF_USERS_ALLOW_SIGN_UP`, `GF_SERVER_DOMAIN`, `GF_LOG_MODE`, `GF_LOG_FILTERS` |

### Running a single module

Each module has its own run instructions in its README. In short:

```bash
mvn -pl gym-app -am spring-boot:run
```

Outside Docker, services that register with Eureka need
`EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://localhost:8761/eureka/`, because the default URL uses the Docker host name
`eureka-server`.

## Testing

| Scope | Command |
|---|---|
| Whole project | `mvn clean verify` (the `integration-tests` module needs Docker) |
| One module | `mvn -pl <module> -am test` |

Test types used across the project: JUnit 5 + Mockito unit tests, MockMvc controller tests, `@DataJpaTest` and
`@DataMongoTest` persistence tests, Cucumber feature suites in `gym-app` and `trainer-stats-app`, and the
Testcontainers-based end-to-end suite in `integration-tests`. See each module's README for details.

## Monitoring

`docker-compose.yaml` starts Prometheus and Grafana. [`prometheus.yaml`](prometheus.yaml) is configured to scrape
`gym-app` at `/actuator/prometheus`. Grafana data sources and dashboards are configured manually in the Grafana UI.
