package io.github.george_al3xander.integration.support;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import io.cucumber.java.AfterAll;
import io.cucumber.java.BeforeAll;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.DockerImageName;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

public final class IntegrationEnvironment {

    public static final String INTERNAL_KEY_HEADER = "X-Internal-Api-Key";
    public static final String INTERNAL_KEY = "integration-test-key";
    public static final String CORRELATION_HEADER = "X-Correlation-ID";

    public static final int GYM_PORT = 18081;
    public static final int TRAINER_STATS_PORT = 18082;

    public static final MySQLContainer<?> MYSQL =
            new MySQLContainer<>(DockerImageName.parse("mysql:8.2.0"))
                    .withDatabaseName("gym")
                    .withUsername("gym")
                    .withPassword("gym-password");

    public static final GenericContainer<?> ACTIVEMQ =
            new GenericContainer<>(DockerImageName.parse("apache/activemq-classic:6.1.6"))
                    .withEnv("ACTIVEMQ_ADMIN_LOGIN", "admin")
                    .withEnv("ACTIVEMQ_ADMIN_PASSWORD", "admin")
                    .withExposedPorts(61616)
                    .waitingFor(Wait.forListeningPort());

    public static final GenericContainer<?> MONGO =
            new GenericContainer<>(DockerImageName.parse("mongo:7.0"))
                    .withExposedPorts(27017)
                    .waitingFor(Wait.forListeningPort());

    public static Process gymProcess;
    public static Process trainerStatsProcess;
    public static MongoClient mongoClient;

    private IntegrationEnvironment() {
    }

    @BeforeAll
    public static void startEnvironment() throws Exception {
        MYSQL.start();

        String mysqlUrl = "jdbc:mysql://" + MYSQL.getHost() + ":" + MYSQL.getMappedPort(3306)
                + "/gym?useSSL=false&allowPublicKeyRetrieval=true";

        ACTIVEMQ.start();
        MONGO.start();

        Path integrationDir = Path.of("").toAbsolutePath();

        Path gymJar = integrationDir.resolve("../gym-app/target/gym-app.jar").normalize();
        Path trainerStatsJar =
                integrationDir.resolve("../trainer-stats-app/target/trainer-stats-app.jar").normalize();

        requireJar(gymJar);
        requireJar(trainerStatsJar);

        String brokerUrl = "tcp://" + ACTIVEMQ.getHost() + ":" + ACTIVEMQ.getMappedPort(61616);
        String mongoUri = "mongodb://" + MONGO.getHost() + ":" + MONGO.getMappedPort(27017) + "/trainer_stats";

        trainerStatsProcess = startService(
                trainerStatsJar,
                integrationDir.resolve("target/trainer-stats-integration.log"),
                "--server.port=" + TRAINER_STATS_PORT,
                "--spring.mongodb.uri=" + mongoUri,
                "--spring.activemq.broker.url=" + brokerUrl,
                "--spring.activemq.broker-url=" + brokerUrl,
                "--spring.activemq.user=admin",
                "--spring.activemq.password=admin",
                "--app.trainer-workload.queue-name=trainer-workload",
                "--app.correlation-id.header=" + CORRELATION_HEADER,
                "--app.internal-key.header=" + INTERNAL_KEY_HEADER,
                "--app.internal-key.value=" + INTERNAL_KEY,
                "--app.jwt.secret=MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE=",
                "--app.jwt.expiration=PT1H",
                "--eureka.client.enabled=false",
                "--spring.cloud.discovery.enabled=false"
        );

        gymProcess = startService(
                gymJar,
                integrationDir.resolve("target/gym-integration.log"),
                "--server.port=" + GYM_PORT,
                "--spring.datasource.url=" + mysqlUrl,
                "--spring.datasource.username=" + MYSQL.getUsername(),
                "--spring.datasource.password=" + MYSQL.getPassword(),
                "--spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver",
                "--spring.activemq.broker.url=" + brokerUrl,
                "--spring.activemq.broker-url=" + brokerUrl,
                "--spring.activemq.user=admin",
                "--spring.activemq.password=admin",
                "--app.trainer-workload.queue-name=trainer-workload",
                "--app.correlation-id.header=" + CORRELATION_HEADER,
                "--app.internal-key.header=" + INTERNAL_KEY_HEADER,
                "--app.internal-key.value=" + INTERNAL_KEY,
                "--app.jwt.secret=MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE=",
                "--app.jwt.expiration=PT1H",
                "--eureka.client.enabled=false",
                "--spring.cloud.discovery.enabled=false"
        );

        waitForGym();
        mongoClient = MongoClients.create(mongoUri);
    }

    @AfterAll
    public static void stopEnvironment() {
        if (mongoClient != null) {
            mongoClient.close();
        }

        stopProcess(gymProcess);
        stopProcess(trainerStatsProcess);

        MONGO.stop();
        ACTIVEMQ.stop();
        MYSQL.stop();
    }

    private static Process startService(Path jar, Path logFile, String... arguments) throws IOException {
        Files.createDirectories(logFile.getParent());

        var command = new java.util.ArrayList<String>();
        command.add("java");
        command.add("-jar");
        command.add(jar.toString());
        command.addAll(List.of(arguments));

        return new ProcessBuilder(command)
                .redirectErrorStream(true)
                .redirectOutput(logFile.toFile())
                .start();
    }

    private static void waitForGym() throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        URI healthUri = URI.create("http://localhost:" + GYM_PORT + "/actuator/health");
        long deadline = System.nanoTime() + Duration.ofMinutes(2).toNanos();

        while (System.nanoTime() < deadline) {
            if (gymProcess != null && !gymProcess.isAlive()) {
                throw new IllegalStateException("Gym process exited during startup");
            }

            try {
                HttpRequest request = HttpRequest.newBuilder(healthUri)
                        .header(INTERNAL_KEY_HEADER, INTERNAL_KEY)
                        .timeout(Duration.ofSeconds(2))
                        .GET()
                        .build();

                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() == 200) {
                    return;
                }
            } catch (Exception ignored) {
            }

            Thread.sleep(500);
        }

        throw new IllegalStateException("Gym did not become ready. Check target/gym-integration.log");
    }

    private static void requireJar(Path jar) {
        if (!Files.isRegularFile(jar)) {
            throw new IllegalStateException(
                    "Service JAR not found: " + jar +
                            ". Run the integration test from the root reactor with mvn clean verify."
            );
        }
    }

    private static void stopProcess(Process process) {
        if (process == null) {
            return;
        }

        process.destroy();
        try {
            if (!process.waitFor(5, java.util.concurrent.TimeUnit.SECONDS)) {
                process.destroyForcibly();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            process.destroyForcibly();
        }
    }
}