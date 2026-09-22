package io.github.George_Al3xander.cucumber.steps;


import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.github.George_Al3xander.dao.TrainingTypeDao;
import io.github.George_Al3xander.dto.trainee.TraineeProfileResponse;
import io.github.George_Al3xander.dto.trainee.TraineeRegistrationRequest;
import io.github.George_Al3xander.dto.trainee.UpdateTraineeRequest;
import io.github.George_Al3xander.dto.trainee.UpdateTraineeTrainerListRequest;
import io.github.George_Al3xander.dto.trainer.TrainerSummaryResponse;
import io.github.George_Al3xander.dto.user.ActivateUserRequest;
import io.github.George_Al3xander.model.Trainee;
import io.github.George_Al3xander.model.Trainer;
import io.github.George_Al3xander.model.Training;
import io.github.George_Al3xander.model.TrainingType;
import io.github.George_Al3xander.service.TraineeService;
import io.github.George_Al3xander.service.TrainerService;
import io.github.George_Al3xander.service.TrainingService;
import io.github.common.config.InternalApiKeyProperties;
import io.github.common.dto.auth.CredentialsDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;


public class ManageTraineeSteps {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private InternalApiKeyProperties apiKeyProperties;

    @Autowired
    private TraineeService traineeService;

    @Autowired
    private TrainerService trainerService;

    @Autowired
    private TrainingService trainingService;

    @Autowired
    private TrainingTypeDao trainingTypeDao;

    @Autowired
    private GymApiTestContext context;

    @Given("a training type {string} exists")
    public void createTrainingType(String name) {
        TrainingType type = new TrainingType();
        type.setTrainingTypeName(name);
        context.getTrainingTypesByName().put(name, trainingTypeDao.save(type));
    }

    @Given("trainer {string} {string} specializing in {string} is registered with username {string}")
    public void registerTrainer(String firstName, String lastName, String specialization, String username) {
        Trainer trainer = new Trainer();
        trainer.setFirstName(firstName);
        trainer.setLastName(lastName);
        trainer.setIsActive(true);
        trainer.setSpecialization(context.getTrainingTypesByName().get(specialization));

        trainerService.saveTrainer(trainer);

        trainer.setUsername(username);
        trainerService.updateTrainer(trainer);
    }

    @Given("trainer {string} is deactivated")
    public void deactivateTrainer(String username) {
        Trainer trainer = trainerService.getTrainerByUsername(username);
        trainer.setIsActive(false);
        trainerService.updateTrainer(trainer);
    }

    @Given("trainee {string} {string} is registered with username {string}")
    public void registerTrainee(String firstName, String lastName, String username) {
        Trainee trainee = new Trainee();
        trainee.setFirstName(firstName);
        trainee.setLastName(lastName);
        trainee.setIsActive(true);

        traineeService.saveTrainee(trainee);

        trainee.setUsername(username);
        traineeService.updateTrainee(trainee);
    }

    @Given("trainee {string} is deactivated")
    public void deactivateTrainee(String username) {
        Trainee trainee = traineeService.getTraineeByUsername(username);
        trainee.setIsActive(false);
        traineeService.updateTrainee(trainee);
    }

    @Given("a training named {string} of type {string} on {string} lasting {int} seconds exists between trainee {string} and trainer {string}")
    public void createTraining(
            String trainingName,
            String trainingType,
            String date,
            int duration,
            String traineeUsername,
            String trainerUsername
    ) {
        Training training = new Training();
        training.setTrainingName(trainingName);
        training.setTrainingType(context.getTrainingTypesByName().get(trainingType));
        training.setTrainingDate(LocalDateTime.parse(date));
        training.setDurationSeconds(duration);
        training.setTrainee(traineeService.getTraineeByUsername(traineeUsername));
        training.setTrainer(trainerService.getTrainerByUsername(trainerUsername));

        trainingService.saveTraining(training);
    }

    @When("I register a trainee with first name {string}, last name {string}, date of birth {string} and address {string}")
    public void registerTraineeViaApi(String firstName, String lastName, String dob, String address) throws Exception {
        TraineeRegistrationRequest request = new TraineeRegistrationRequest();
        request.setFirstName(firstName);
        request.setLastName(lastName);
        request.setDateOfBirth(LocalDate.parse(dob));
        request.setAddress(address);

        performAuthenticated(post("/api/v1/trainees").content(objectMapper.writeValueAsString(request)));
        captureCredentialsIfPresent();
    }

    @When("I register a trainee with first name {string} and last name {string}")
    public void registerTraineeMinimal(String firstName, String lastName) throws Exception {
        TraineeRegistrationRequest request = new TraineeRegistrationRequest();
        request.setFirstName(firstName);
        request.setLastName(lastName);

        performAuthenticated(post("/api/v1/trainees").content(objectMapper.writeValueAsString(request)));
        captureCredentialsIfPresent();
    }

    @When("I attempt to register a trainee without a first name")
    public void registerTraineeWithoutFirstName() throws Exception {
        TraineeRegistrationRequest request = new TraineeRegistrationRequest();
        request.setLastName("Someone");

        performAuthenticated(post("/api/v1/trainees").content(objectMapper.writeValueAsString(request)));
    }

    @When("I register a trainee without providing the internal API key")
    public void registerTraineeWithoutApiKey() throws Exception {
        TraineeRegistrationRequest request = new TraineeRegistrationRequest();
        request.setFirstName("No");
        request.setLastName("Auth");

        context.setResult(
                mockMvc.perform(
                                post("/api/v1/trainees")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(objectMapper.writeValueAsString(request))
                        )
                        .andReturn()
        );
    }

    private void captureCredentialsIfPresent() throws Exception {
        if (context.getResult().getResponse().getStatus() == 200) {
            CredentialsDTO credentials = objectMapper.readValue(
                    context.getResult().getResponse().getContentAsString(), CredentialsDTO.class
            );
            context.setLastRegisteredUsername(credentials.getUsername());
            context.setLastRegisteredPassword(credentials.getPassword());
        }
    }

    @When("I request the profile for trainee {string}")
    public void getTraineeProfile(String username) throws Exception {
        performAuthenticated(get("/api/v1/trainees/{username}", username));
    }

    @When("I request the profile for trainee {string} without providing the internal API key")
    public void getTraineeProfileWithoutApiKey(String username) throws Exception {
        context.setResult(mockMvc.perform(get("/api/v1/trainees/{username}", username)).andReturn());
    }

    @Then("I should be able to retrieve the newly registered trainee's profile with first name {string} and last name {string}")
    public void retrieveRegisteredProfile(String firstName, String lastName) throws Exception {
        assertThat(context.getLastRegisteredUsername()).isNotBlank();

        performAuthenticated(get("/api/v1/trainees/{username}", context.getLastRegisteredUsername()));

        assertThat(context.getResult().getResponse().getStatus()).isEqualTo(200);

        TraineeProfileResponse profile = readResponse(TraineeProfileResponse.class);
        assertThat(profile.getFirstName()).isEqualTo(firstName);
        assertThat(profile.getLastName()).isEqualTo(lastName);
    }

    @When("I update trainee {string} with first name {string}, last name {string} and active status {string}")
    public void updateTrainee(String username, String firstName, String lastName, String active) throws Exception {
        UpdateTraineeRequest request = new UpdateTraineeRequest();
        request.setFirstName(firstName);
        request.setLastName(lastName);
        request.setIsActive(Boolean.parseBoolean(active));

        performAuthenticated(put("/api/v1/trainees/{username}", username).content(objectMapper.writeValueAsString(request)));
    }

    @When("I update trainee {string} without a first name")
    public void updateTraineeWithoutFirstName(String username) throws Exception {
        UpdateTraineeRequest request = new UpdateTraineeRequest();
        request.setLastName("Someone");
        request.setIsActive(true);

        performAuthenticated(put("/api/v1/trainees/{username}", username).content(objectMapper.writeValueAsString(request)));
    }

    @When("I delete trainee {string}")
    public void deleteTrainee(String username) throws Exception {
        performAuthenticated(delete("/api/v1/trainees/{username}", username));
    }

    @Then("trainee {string} should no longer exist")
    public void verifyTraineeDeleted(String username) {
        assertThrows(RuntimeException.class, () -> traineeService.getTraineeByUsername(username));
    }

    @When("I set the active status of trainee {string} to {string}")
    public void setActiveStatus(String username, String active) throws Exception {
        ActivateUserRequest request = new ActivateUserRequest(Boolean.parseBoolean(active));

        performAuthenticated(patch("/api/v1/trainees/{username}/activate", username).content(objectMapper.writeValueAsString(request)));
    }

    @Then("trainee {string} should be active")
    public void verifyTraineeActive(String username) {
        assertThat(traineeService.getTraineeByUsername(username).getIsActive()).isTrue();
    }

    @Then("trainee {string} should be inactive")
    public void verifyTraineeInactive(String username) {
        assertThat(traineeService.getTraineeByUsername(username).getIsActive()).isFalse();
    }

    @When("I request unassigned trainers for trainee {string}")
    public void getUnassignedTrainers(String username) throws Exception {
        performAuthenticated(get("/api/v1/trainees/{username}/unassigned-trainers", username));
    }

    @When("I keep trainers {string} from trainee {string}'s trainer list")
    public void keepTrainers(String trainerUsernames, String traineeUsername) throws Exception {
        UpdateTraineeTrainerListRequest request = new UpdateTraineeTrainerListRequest(
                Arrays.stream(trainerUsernames.split(",")).map(String::trim).toList()
        );

        performAuthenticated(put("/api/v1/trainees/{username}/trainers", traineeUsername).content(objectMapper.writeValueAsString(request)));
    }

    @When("I attempt to remove an empty trainer list from trainee {string}")
    public void removeEmptyTrainerList(String traineeUsername) throws Exception {
        UpdateTraineeTrainerListRequest request = new UpdateTraineeTrainerListRequest(List.of());

        performAuthenticated(put("/api/v1/trainees/{username}/trainers", traineeUsername).content(objectMapper.writeValueAsString(request)));
    }

    @Then("the returned trainers list should contain trainer {string}")
    public void verifyTrainersListContains(String username) throws Exception {
        List<TrainerSummaryResponse> trainers = readResponseList(TrainerSummaryResponse.class);
        assertThat(trainers).extracting(TrainerSummaryResponse::getUsername).contains(username);
    }

    @Then("the returned trainers list should not contain trainer {string}")
    public void verifyTrainersListDoesNotContain(String username) throws Exception {
        List<TrainerSummaryResponse> trainers = readResponseList(TrainerSummaryResponse.class);
        assertThat(trainers).extracting(TrainerSummaryResponse::getUsername).doesNotContain(username);
    }

    @When("I request trainings for trainee {string} from {string} to {string}")
    public void getTrainingsInRange(String username, String from, String to) throws Exception {
        performAuthenticated(
                get("/api/v1/trainees/{username}/trainings", username)
                        .param("fromDate", from)
                        .param("toDate", to)
        );
    }

    @When("I request trainings for trainee {string} filtered by trainer first name {string} only")
    public void getTrainingsWithIncompletePair(String username, String trainerFirstName) throws Exception {
        performAuthenticated(
                get("/api/v1/trainees/{username}/trainings", username)
                        .param("trainerFirstName", trainerFirstName)
        );
    }

    @Then("the trainings response should contain {int} training")
    @Then("the trainings response should contain {int} trainings")
    public void verifyTrainingsCount(int count) throws Exception {
        List<Map<String, Object>> trainings = readResponseListAsMaps();
        assertThat(trainings).hasSize(count);
    }

    @Then("the trainings response should contain a training named {string}")
    public void verifyTrainingsContainsName(String name) throws Exception {
        List<Map<String, Object>> trainings = readResponseListAsMaps();
        assertThat(trainings).extracting(t -> t.get("trainingName")).contains(name);
    }

    @Then("the response status should be {int}")
    public void checkStatus(int statusCode) {
        assertThat(context.getResult().getResponse().getStatus()).isEqualTo(statusCode);
    }

    @Then("the response should contain error message {string}")
    public void checkErrorMessage(String expectedMessage) throws Exception {
        assertThat(context.getResult().getResponse().getContentAsString()).contains(expectedMessage);
    }

    @Then("the response should contain a validation error for field {string}")
    public void checkValidationErrorField(String field) throws Exception {
        Map<String, String> errors = objectMapper.readValue(
                context.getResult().getResponse().getContentAsString(), new TypeReference<>() {
                }
        );
        assertThat(errors).containsKey(field);
    }

    @Then("the response should contain generated credentials")
    public void checkGeneratedCredentials() throws Exception {
        CredentialsDTO credentials = readResponse(CredentialsDTO.class);
        assertThat(credentials.getUsername()).isNotBlank();
        assertThat(credentials.getPassword()).isNotBlank();
    }

    @Then("the trainee profile should have first name {string} and last name {string}")
    public void checkTraineeProfileNames(String firstName, String lastName) throws Exception {
        TraineeProfileResponse profile = readResponse(TraineeProfileResponse.class);
        assertThat(profile.getFirstName()).isEqualTo(firstName);
        assertThat(profile.getLastName()).isEqualTo(lastName);
    }

    private void performAuthenticated(MockHttpServletRequestBuilder builder) throws Exception {
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                "tester", null, List.of(new SimpleGrantedAuthority("INTERNAL_SERVICE"))
        );

        context.setResult(
                mockMvc.perform(
                                builder
                                        .header(apiKeyProperties.getHeader(), apiKeyProperties.getValue())
                                        .with(SecurityMockMvcRequestPostProcessors.authentication(authentication))
                                        .contentType(MediaType.APPLICATION_JSON)
                        )
                        .andReturn()
        );
    }

    private <T> T readResponse(Class<T> type) throws Exception {
        return objectMapper.readValue(context.getResult().getResponse().getContentAsString(), type);
    }

    private <T> List<T> readResponseList(Class<T> type) throws Exception {
        return objectMapper.readValue(
                context.getResult().getResponse().getContentAsString(),
                objectMapper.getTypeFactory().constructCollectionType(List.class, type)
        );
    }

    private List<Map<String, Object>> readResponseListAsMaps() throws Exception {
        return objectMapper.readValue(
                context.getResult().getResponse().getContentAsString(), new TypeReference<>() {
                }
        );
    }
}
