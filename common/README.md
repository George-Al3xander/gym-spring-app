# common

Shared library used by the Gym CRM services. It is a plain jar (the Spring Boot repackaging is skipped) with no runtime
of its own.

Used by: [gym-app](../gym-app/README.md), [api-gateway](../api-gateway/README.md),
[trainer-stats-app](../trainer-stats-app/README.md) and [integration-tests](../integration-tests/README.md).

Base package: `io.github.common`.

## Contents

| Class | Description |
|---|---|
| `auth.jwt.JwtUtil` | Generates and parses HS256 JWTs: `generateToken`, `extractUsername`, `isTokenExpired`. The secret is Base64 encoded |
| `auth.jwt.JwtRequestFilter` | Reads `Authorization: Bearer`, validates the token and sets the authentication with the `USER` authority. Responds `401` on an invalid JWT |
| `auth.InternalApiKeyFilter` | Requires the internal API key header to match the configured value (`401` otherwise) and sets the `INTERNAL_SERVICE` authority. Used by `gym-app` and `trainer-stats-app` |
| `config.JwtProperties` | Binds `app.jwt.secret` and `app.jwt.expiration` |
| `config.InternalApiKeyProperties` | Binds `app.internal-key.header` and `app.internal-key.value` |
| `dto.auth.CredentialsDTO` | Username and password (exactly 10 characters) |
| `dto.trainer.TrainerWorkloadRequest` | Workload event sent over ActiveMQ and accepted by `trainer-stats-app` (`correlationId`, trainer data, `trainingDate`, `trainingDuration` in seconds, `actionType` `ADD` or `DELETE`) |
| `exception.Gym*Exception` | `GymEntityNotFoundException`, `GymBadCredentialsException`, `GymActivationStateConflictException`, `GymEntityInUseException` |

The `@ConfigurationProperties` classes are not registered automatically; each application enables them with
`@EnableConfigurationProperties` (done in the `App`/`*Application` classes).

## Dependencies

Spring Security (core, web), servlet API (Tomcat embed), Jakarta Validation API, Spring Boot and JJWT. Lombok comes from
the parent POM.

## Build

```bash
mvn -pl common install
# or build it together with a dependent module
mvn -pl gym-app -am clean package
```

Tests: `mvn -pl common test` (a single placeholder test).
