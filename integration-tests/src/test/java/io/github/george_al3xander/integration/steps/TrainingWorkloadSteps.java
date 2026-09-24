package io.github.george_al3xander.integration.steps;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import io.cucumber.java.AfterAll;
import io.cucumber.java.Before;
import io.cucumber.java.BeforeAll;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.bson.Document;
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
import java.sql.*;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.testcontainers.shaded.org.awaitility.Awaitility.await;

public class TrainingWorkloadSteps {

    private static final String INTERNAL_KEY_HEADER = "X-Internal-Api-Key";
    private static final String INTERNAL_KEY = "integration-test-key";
    private static final String CORRELATION_HEADER = "X-Correlation-ID";

    private static final String TRAINER_USERNAME = "integration.trainer";
    private static final String TRAINEE_USERNAME = "integration.trainee";

    private static final int GYM_PORT = 18081;
    private static final int TRAINER_STATS_PORT = 18082;

    private static final MySQLContainer<?> MYSQL =
            new MySQLContainer<>(DockerImageName.parse("mysql:8.2.0"))
                    .withDatabaseName("gym")
                    .withUsername("gym")
                    .withPassword("gym-password");

    private static final GenericContainer<?> ACTIVEMQ =
            new GenericContainer<>(DockerImageName.parse("apache/activemq-classic:6.1.6"))
                    .withEnv("ACTIVEMQ_ADMIN_LOGIN", "admin")
                    .withEnv("ACTIVEMQ_ADMIN_PASSWORD", "admin")
                    .withExposedPorts(61616)
                    .waitingFor(Wait.forListeningPort());

    private static final GenericContainer<?> MONGO =
            new GenericContainer<>(DockerImageName.parse("mongo:7.0"))
                    .withExposedPorts(27017)
                    .waitingFor(Wait.forListeningPort());

    private static Process gymProcess;
    private static Process trainerStatsProcess;
    private static MongoClient mongoClient;

    private int responseStatus;

    @Before
    public void cleanMongo() {
        mongoClient
                .getDatabase("trainer_stats")
                .drop();
    }

    @BeforeAll
    public static void startEnvironment() throws Exception {
        MYSQL.start();

        String mysqlHost = MYSQL.getHost();
        int mysqlPort = MYSQL.getMappedPort(3306);

        String mysqlUrl = "jdbc:mysql://" + mysqlHost + ":" + mysqlPort
                + "/gym?useSSL=false&allowPublicKeyRetrieval=true";

        ACTIVEMQ.start();
        MONGO.start();

        Path integrationDir = Path.of("").toAbsolutePath();

        Path gymJar = integrationDir.resolve("../gym-app/target/gym-app.jar")
                .normalize();
        Path trainerStatsJar =
                integrationDir.resolve("../trainer-stats-app/target/trainer-stats-app.jar")
                        .normalize();

        requireJar(gymJar);
        requireJar(trainerStatsJar);

        String brokerUrl = "tcp://"
                + ACTIVEMQ.getHost()
                + ":"
                + ACTIVEMQ.getMappedPort(61616);

        String mongoUri = "mongodb://"
                + MONGO.getHost()
                + ":"
                + MONGO.getMappedPort(27017)
                + "/trainer_stats";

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

    @Given("a trainee and trainer exist in Gym")
    public void seedGymUsers() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                MYSQL.getJdbcUrl(),
                MYSQL.getUsername(),
                MYSQL.getPassword()
        )) {
            long trainingTypeId = findOrCreateCardioType(connection);

            long traineeId = findOrCreateUser(
                    connection,
                    TRAINEE_USERNAME,
                    "Test",
                    "Trainee"
            );
            ensureTrainee(connection, traineeId);

            long trainerId = findOrCreateUser(
                    connection,
                    TRAINER_USERNAME,
                    "Test",
                    "Trainer"
            );
            ensureTrainer(connection, trainerId, trainingTypeId);
        }
    }

    @When("I add a {int} second training for the trainer in March {int}")
    public void addTraining(int duration, int year) {
        String correlationId = "cucumber-training-" + System.nanoTime();

        responseStatus = given()
                .contentType("application/json")
                .header(INTERNAL_KEY_HEADER, INTERNAL_KEY)
                .header(CORRELATION_HEADER, correlationId)
                .body(Map.of(
                        "traineeUsername", TRAINEE_USERNAME,
                        "trainerUsername", TRAINER_USERNAME,
                        "trainingName", "Cucumber integration training",
                        "trainingDate", year + "-03-15T10:00:00",
                        "durationSeconds", duration,
                        "trainingTypeId", 1
                ))
                .when()
                .post("http://localhost:" + GYM_PORT + "/api/v1/trainings")
                .statusCode();

        expectedDuration = duration;
        expectedYear = year;
    }

    private static int expectedDuration;
    private static int expectedYear;

    @Then("Gym responds with status {int}")
    public void gymRespondsWithStatus(int expectedStatus) {
        assertEquals(expectedStatus, responseStatus);
    }

    @Then("Trainer Stats records {int} seconds for that trainer in March {int}")
    public void workloadIsUpdated(int duration, int year) {
        assertEquals(duration, expectedDuration);
        assertEquals(year, expectedYear);

        MongoCollection<Document> collection = mongoClient
                .getDatabase("trainer_stats")
                .getCollection("trainer_workloads");

        await()
                .atMost(Duration.ofSeconds(20))
                .pollInterval(Duration.ofMillis(250))
                .untilAsserted(() -> {
                    Document trainer = collection.find(
                            new Document("trainerUsername", TRAINER_USERNAME)
                    ).first();

                    assertNotNull(trainer, "Trainer workload document was not created");

                    List<Document> years = trainer.getList("years", Document.class);
                    Document yearDocument = years.stream()
                            .filter(item -> item.getInteger("year") == year)
                            .findFirst()
                            .orElse(null);

                    assertNotNull(yearDocument, "Expected workload year was not recorded");

                    List<Document> months =
                            yearDocument.getList("months", Document.class);

                    Document monthDocument = months.stream()
                            .filter(item -> item.getInteger("month") == 3)
                            .findFirst()
                            .orElse(null);

                    assertNotNull(monthDocument, "Expected workload month was not recorded");
                    assertEquals(
                            duration,
                            monthDocument.getInteger("trainingSummaryDuration")
                    );
                });
    }

    private String requestedTrainerUsername = TRAINER_USERNAME;

    @Given("the docker environment is up and running")
    public void dockerEnvironmentIsUpAndRunning() {
        if (gymProcess == null || !gymProcess.isAlive()) {
            throw new IllegalStateException("Gym service is not running");
        }
        if (trainerStatsProcess == null || !trainerStatsProcess.isAlive()) {
            throw new IllegalStateException("Trainer Stats service is not running");
        }
    }

    @Given("a mongo collection {string} exists")
    public void mongoCollection(String collectionName) {
        MongoDatabase database = mongoClient.getDatabase("trainer_stats");

        if (!database.listCollectionNames()
                .into(new ArrayList<>())
                .contains(collectionName)) {

            database.createCollection(collectionName);
        }

    }

    @Given("a trainer is registered with specialization {string}")
    public void trainerIsRegisteredWithSpecialization(String specialization) throws Exception {
        // The current seed setup registers the integration trainer with CARDIO.
        if (!"CARDIO".equalsIgnoreCase(specialization)) {
            throw new IllegalArgumentException(
                    "This test setup only seeds CARDIO; requested: " + specialization
            );
        }

        seedGymUsers();
        requestedTrainerUsername = TRAINER_USERNAME;
    }

    @Given("a trainee is registered")
    public void traineeIsRegistered() throws Exception {
        seedGymUsers();
    }

    @When("the trainee books a training with the trainer for {int} seconds")
    public void traineeBooksTrainingWithTrainer(int duration) {
        requestedTrainerUsername = TRAINER_USERNAME;
        submitTraining(duration, requestedTrainerUsername);
    }

    @When("the trainee books a training with a non-existent trainer username {string}")
    public void traineeBooksTrainingWithNonexistentTrainer(String username) {
        requestedTrainerUsername = username;
        submitTraining(3600, username);
    }

    @Then("the training should be created successfully in the Gym service")
    public void trainingShouldBeCreatedSuccessfully() {
        assertEquals(201, responseStatus);
    }

    @Then("the request should fail with status {int}")
    public void requestShouldFailWithStatus(int expectedStatus) {
        assertEquals(expectedStatus, responseStatus);
    }

    @Then("the trainer's workload should eventually be recorded in the Trainer Stats service")
    public void trainerWorkloadShouldEventuallyBeRecorded() {
        MongoCollection<Document> collection = mongoClient
                .getDatabase("trainer_stats")
                .getCollection("trainer_workloads");

        await()
                .atMost(Duration.ofSeconds(20))
                .pollInterval(Duration.ofMillis(250))
                .untilAsserted(() -> {
                    Document trainer = collection.find(
                            new Document("trainerUsername", TRAINER_USERNAME)
                    ).first();

                    assertNotNull(trainer, "Trainer workload document was not created");

                    List<Document> years = trainer.getList("years", Document.class);
                    Document yearDocument = years.stream()
                            .filter(year -> year.getInteger("year") == 2025)
                            .findFirst()
                            .orElse(null);

                    assertNotNull(yearDocument, "Workload year was not recorded");

                    List<Document> months =
                            yearDocument.getList("months", Document.class);

                    Document march = months.stream()
                            .filter(month -> month.getInteger("month") == 3)
                            .findFirst()
                            .orElse(null);

                    assertNotNull(march, "March workload was not recorded");
                    assertEquals(
                            expectedDuration,
                            march.getInteger("trainingSummaryDuration")
                    );
                });
    }

    @Given("the ActiveMQ broker is stopped")
    public void activeMqBrokerIsStopped() {
        ACTIVEMQ.stop();
    }

    @Then("no workload message should ever reach the queue")
    public void noWorkloadMessageShouldReachTheQueue() throws InterruptedException {
        Thread.sleep(5_000);

        MongoCollection<Document> collection = mongoClient
                .getDatabase("trainer_stats")
                .getCollection("trainer_workloads");

        Document trainer = collection.find(
                new Document("trainerUsername", TRAINER_USERNAME)
        ).first();

        assertEquals(
                null,
                trainer,
                "Trainer Stats processed a workload even though ActiveMQ was stopped"
        );
    }

    @Then("the ActiveMQ broker is restarted")
    public void activeMqBrokerIsRestarted() {
        ACTIVEMQ.start();
    }

    private void submitTraining(int duration, String trainerUsername) {
        String correlationId = "cucumber-training-" + System.nanoTime();

        responseStatus = given()
                .contentType("application/json")
                .header(INTERNAL_KEY_HEADER, INTERNAL_KEY)
                .header(CORRELATION_HEADER, correlationId)
                .body(Map.of(
                        "traineeUsername", TRAINEE_USERNAME,
                        "trainerUsername", trainerUsername,
                        "trainingName", "Cucumber integration training",
                        "trainingDate", "2025-03-15T10:00:00",
                        "durationSeconds", duration,
                        "trainingTypeId", 1
                ))
                .when()
                .post("http://localhost:" + GYM_PORT + "/api/v1/trainings")
                .statusCode();

        expectedDuration = duration;
        expectedYear = 2025;
    }

    private static long findOrCreateCardioType(Connection connection) throws Exception {
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(
                     "SELECT id FROM training_types " +
                             "WHERE training_type_name = 'CARDIO' LIMIT 1"
             )) {
            if (result.next()) {
                return result.getLong("id");
            }
        }

        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO training_types (training_type_name) VALUES ('CARDIO')",
                Statement.RETURN_GENERATED_KEYS
        )) {
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new IllegalStateException("Could not create CARDIO training type");
                }
                return keys.getLong(1);
            }
        }
    }

    private static long findOrCreateUser(
            Connection connection,
            String username,
            String firstName,
            String lastName
    ) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id FROM users WHERE username = ?"
        )) {
            statement.setString(1, username);
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return result.getLong("id");
                }
            }
        }

        try (PreparedStatement statement = connection.prepareStatement(
                """
                        INSERT INTO users (first_name, last_name, username, password, is_active)
                        VALUES (?, ?, ?, ?, TRUE)
                        """,
                Statement.RETURN_GENERATED_KEYS
        )) {
            statement.setString(1, firstName);
            statement.setString(2, lastName);
            statement.setString(3, username);
            statement.setString(4, "integration-test-password");
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new IllegalStateException("Could not create user " + username);
                }
                return keys.getLong(1);
            }
        }
    }

    private static void ensureTrainee(Connection connection, long userId) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id FROM trainees WHERE id = ?"
        )) {
            statement.setLong(1, userId);
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return;
                }
            }
        }

        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO trainees (id, date_of_birth, address) VALUES (?, NULL, ?)"
        )) {
            statement.setLong(1, userId);
            statement.setString(2, "Integration test");
            statement.executeUpdate();
        }
    }

    private static void ensureTrainer(
            Connection connection,
            long userId,
            long trainingTypeId
    ) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id FROM trainers WHERE id = ?"
        )) {
            statement.setLong(1, userId);
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return;
                }
            }
        }

        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO trainers (id, specialization) VALUES (?, ?)"
        )) {
            statement.setLong(1, userId);
            statement.setLong(2, trainingTypeId);
            statement.executeUpdate();
        }
    }

    private static Process startService(
            Path jar,
            Path logFile,
            String... arguments
    ) throws IOException {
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

                HttpResponse<String> response = client.send(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                );

                if (response.statusCode() == 200) {
                    return;
                }
            } catch (Exception ignored) {
                // The application may not have finished starting yet.
            }

            Thread.sleep(500);
        }

        throw new IllegalStateException(
                "Gym did not become ready. Check target/gym-integration.log"
        );
    }

    private static void requireJar(Path jar) {
        if (!Files.isRegularFile(jar)) {
            throw new IllegalStateException(
                    "Service JAR not found: " + jar +
                            ". Run the integration test from the root reactor with `mvn clean verify`."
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