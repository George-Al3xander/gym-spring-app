# eureka-server

Netflix Eureka service registry for the Gym CRM system. [api-gateway](../api-gateway/README.md),
[gym-app](../gym-app/README.md) and [trainer-stats-app](../trainer-stats-app/README.md) register here, and the gateway
uses it to resolve `lb://gym-app`.

- Port: **8761**
- Dashboard: http://localhost:8761
- Stack: Spring Boot 4.1.1, `spring-cloud-starter-netflix-eureka-server` (`@EnableEurekaServer` on
  `EurekaServerApplication`)
- The server does not register with itself (`register-with-eureka=false`, `fetch-registry=false`), has no security, and
  silences the `com.netflix.eureka` and `com.netflix.discovery` loggers.
- Clients use `http://eureka-server:8761/eureka/` by default (the Docker Compose service name). Outside Docker set
  `EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://localhost:8761/eureka/` on the clients.

## Build and run

```bash
mvn -pl eureka-server clean package
mvn -pl eureka-server spring-boot:run
# or
java -jar eureka-server/target/eureka-server.jar
```

The Dockerfile copies `target/*.jar`, so build before `docker compose build`. Start this service first when running the
system without Docker. See the [root README](../README.md).

## Testing

```bash
mvn -pl eureka-server test
```

`EurekaServerApplicationTests` is a context-load test.
