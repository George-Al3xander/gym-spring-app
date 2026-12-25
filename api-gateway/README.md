# api-gateway

Single entry point of the Gym CRM system. It authenticates users, issues and revokes JWTs, and proxies API calls to
[gym-app](../gym-app/README.md).

- Port: **8080**
- Registers with Eureka as `api-gateway`
- Stack: Spring Boot 4.1.1, Spring Cloud Gateway **Server WebMVC** (servlet based, not reactive), Spring Security,
  Spring Data JPA, Eureka client
- Uses the [common](../common/README.md) module for JWT utilities and shared DTOs/exceptions

## Routing

Defined in `src/main/resources/application.properties`:

| Route id | Predicate | Target | Filter |
|---|---|---|---|
| `gym_app_route` | `Path=/api/**` | `lb://gym-app` (resolved through Eureka) | `AddRequestHeader=<internal key header>, <internal key value>` |

Requests to `/api/**` get the internal API key header added; `gym-app` rejects requests without it. `trainer-stats-app`
is not routed through the gateway.

## Authentication API

The gateway owns authentication. It checks credentials against the `users` table (BCrypt hashes) that is created by
`gym-app`'s Flyway migrations, and stores issued tokens in the `tokens` table.

| Method | Path | Description |
|---|---|---|
| POST | `/auth/login` | Body `{ "username", "password" }`. Returns `{ "token": "<jwt>" }`. `401` for bad credentials, `429` when the login key is blocked |
| PUT | `/auth/change-password` | Changes the password (the new password must be exactly 10 characters). Requires a JWT |
| POST | `/auth/logout` | Revokes the current token (204) |
| POST | `/auth/logout-all` | Revokes all tokens of the current user (204) |

Use the token on API calls:

```http
Authorization: Bearer <token>
```

### How tokens are validated

`JwtRequestFilter` reads the bearer token, loads the user through `DatabaseUserDetailsService`, and accepts the request
when the subject matches, the JWT is not expired, **and** the persisted token row is neither expired nor revoked.
Logging out marks the row as revoked and expired.

### Brute-force protection

`BruteForceProtectionServiceImpl` keeps failed attempts in memory, keyed by `username:remoteAddress`. After
`security.brute-force.max-attempts` failures (default 3) the key is blocked for `security.brute-force.lock-time-minutes`
(default 5). A successful login clears the counter.

### Public endpoints

- `/auth/login`
- `POST /api/*/trainees` and `POST /api/*/trainers` (registration)
- `/actuator/**`, `/swagger-ui/**`, `/swagger-resources/**`, `/v2/api-docs/**`, `/v3/api-docs/**`

Everything else requires a valid bearer token. The filter chain is stateless and CSRF is disabled.

## Configuration

Environment variables (see `src/main/resources/application.properties` and the root [`.env.sample`](../.env.sample)):

| Variable | Description |
|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `DB_DRIVER_CLASS_NAME` | Database. Must be the **same database** that `gym-app` migrates |
| `APP_JWT_SECRET` | Base64-encoded HMAC secret, shared with the other services |
| `APP_JWT_EXPIRATION` | Token lifetime, for example `1d` |
| `APP_INTERNAL_KEY_HEADER`, `APP_INTERNAL_KEY_VALUE` | Internal API key header name and value added to proxied requests |
| `security.brute-force.max-attempts`, `security.brute-force.lock-time-minutes` | Optional overrides |

The gateway has no Flyway migrations of its own and relies on the schema created by `gym-app`. The Eureka URL defaults
to `http://eureka-server:8761/eureka/`; outside Docker override it with
`EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://localhost:8761/eureka/`.

## Packages (`io.github.george_al3xander.apigateway`)

`auth`, `config` (security, JWT util bean), `controller` (`AuthenticationController`), `dto/auth`, `exception`
(`GlobalExceptionHandler`), `filter` (`JwtRequestFilter`), `model` (`User`, `Token`), `repository`, `service`,
`service/impl`.

## Build and run

```bash
mvn -pl api-gateway -am clean package
mvn -pl api-gateway spring-boot:run
```

The Dockerfile copies `target/*.jar`, so build before `docker compose build`. See the [root README](../README.md) for
the full stack.

## Testing

```bash
mvn -pl api-gateway -am test
```

| Test | Type |
|---|---|
| `ApiGatewayApplicationTests` | Context load |
| `AuthenticationControllerTest` | Standalone MockMvc with Mockito |
| `AuthenticationServiceImplIT` | `@DataJpaTest` on H2 |
| `BruteForceProtectionServiceImplTest` | Unit |
| `JwtServiceImplTest` | Unit |

Tests use an H2 in-memory database configured in `src/test/resources/application.properties`.
