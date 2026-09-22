package io.github.George_Al3xander.cucumber.steps;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.github.George_Al3xander.dto.trainee.TraineeSummaryResponse;
import io.github.George_Al3xander.dto.trainer.TrainerProfileResponse;
import io.github.George_Al3xander.dto.trainer.TrainerRegistrationRequest;
import io.github.George_Al3xander.dto.trainer.UpdateTrainerRequest;
import io.github.George_Al3xander.dto.user.ActivateUserRequest;
import io.github.George_Al3xander.service.TrainerService;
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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;


public class ManageTrainerSteps {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private InternalApiKeyProperties apiKeyProperties;

    @Autowired
    private TrainerService trainerService;

    @Autowired
    private GymApiTestContext context;

    // -------------------- Registration --------------------

    @When("I register a trainer with first name {string}, last name {string}, specializing in {string}")
    public void registerTrainer(String firstName, String lastName, String specialization) throws Exception {
        TrainerRegistrationRequest request = new TrainerRegistrationRequest();
        request.setFirstName(firstName);
        request.setLastName(lastName);
        request.setSpecializationId(context.getTrainingTypesByName().get(specialization).getId());

        performAuthenticated(post("/api/v1/trainers").content(objectMapper.writeValueAsString(request)));
        captureCredentialsIfPresent();
    }

    @When("I attempt to register a trainer without a first name")
    public void registerTrainerWithoutFirstName() throws Exception {
        TrainerRegistrationRequest request = new TrainerRegistrationRequest();
        request.setLastName("Someone");
        request.setSpecializationId(
                context.getTrainingTypesByName().values().stream().findFirst().orElseThrow().getId()
        );

        performAuthenticated(post("/api/v1/trainers").content(objectMapper.writeValueAsString(request)));
    }

    @When("I attempt to register a trainer without a specialization")
    public void registerTrainerWithoutSpecialization() throws Exception {
        TrainerRegistrationRequest request = new TrainerRegistrationRequest();
        request.setFirstName("No");
        request.setLastName("Specialization");

        performAuthenticated(post("/api/v1/trainers").content(objectMapper.writeValueAsString(request)));
    }

    @When("I attempt to register a trainer with a non-existing specialization id")
    public void registerTrainerWithInvalidSpecialization() throws Exception {
        TrainerRegistrationRequest request = new TrainerRegistrationRequest();
        request.setFirstName("Invalid");
        request.setLastName("Specialization");
        request.setSpecializationId(999_999L);

        performAuthenticated(post("/api/v1/trainers").content(objectMapper.writeValueAsString(request)));
    }

    @When("I register a trainer without providing the internal API key")
    public void registerTrainerWithoutApiKey() throws Exception {
        TrainerRegistrationRequest request = new TrainerRegistrationRequest();
        request.setFirstName("No");
        request.setLastName("Auth");
        request.setSpecializationId(
                context.getTrainingTypesByName().values().stream().findFirst().orElseThrow().getId()
        );

        context.setResult(
                mockMvc.perform(
                                post("/api/v1/trainers")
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

    // -------------------- Profile retrieval --------------------

    @When("I request the profile for trainer {string}")
    public void getTrainerProfile(String username) throws Exception {
        performAuthenticated(get("/api/v1/trainers/{username}", username));
    }

    @When("I request the profile for trainer {string} without providing the internal API key")
    public void getTrainerProfileWithoutApiKey(String username) throws Exception {
        context.setResult(mockMvc.perform(get("/api/v1/trainers/{username}", username)).andReturn());
    }

    @Then("I should be able to retrieve the newly registered trainer's profile with first name {string} and last name {string}")
    public void retrieveRegisteredProfile(String firstName, String lastName) throws Exception {
        assertThat(context.getLastRegisteredUsername()).isNotBlank();

        performAuthenticated(get("/api/v1/trainers/{username}", context.getLastRegisteredUsername()));

        assertThat(context.getResult().getResponse().getStatus()).isEqualTo(200);

        TrainerProfileResponse profile = readResponse(TrainerProfileResponse.class);
        assertThat(profile.getFirstName()).isEqualTo(firstName);
        assertThat(profile.getLastName()).isEqualTo(lastName);
    }

    @Then("the trainer profile should have first name {string} and last name {string}")
    public void checkTrainerProfileNames(String firstName, String lastName) throws Exception {
        TrainerProfileResponse profile = readResponse(TrainerProfileResponse.class);
        assertThat(profile.getFirstName()).isEqualTo(firstName);
        assertThat(profile.getLastName()).isEqualTo(lastName);
    }

    @Then("the trainer profile should have specialization {string}")
    public void checkTrainerSpecialization(String specialization) throws Exception {
        TrainerProfileResponse profile = readResponse(TrainerProfileResponse.class);
        assertThat(profile.getTrainingTypeResponse().getTrainingTypeName()).isEqualTo(specialization);
    }

    @Then("the trainer profile's trainees list should contain {string}")
    public void checkTrainerTraineesList(String username) throws Exception {
        TrainerProfileResponse profile = readResponse(TrainerProfileResponse.class);
        assertThat(profile.getTrainees()).extracting(TraineeSummaryResponse::getUsername).contains(username);
    }

    // -------------------- Profile update --------------------

    @When("I update trainer {string} with first name {string}, last name {string} and active status {string}")
    public void updateTrainer(String username, String firstName, String lastName, String active) throws Exception {
        UpdateTrainerRequest request = new UpdateTrainerRequest();
        request.setFirstName(firstName);
        request.setLastName(lastName);
        request.setIsActive(Boolean.parseBoolean(active));

        performAuthenticated(put("/api/v1/trainers/{username}", username).content(objectMapper.writeValueAsString(request)));
    }

    @When("I update trainer {string} without a first name")
    public void updateTrainerWithoutFirstName(String username) throws Exception {
        UpdateTrainerRequest request = new UpdateTrainerRequest();
        request.setLastName("Someone");
        request.setIsActive(true);

        performAuthenticated(put("/api/v1/trainers/{username}", username).content(objectMapper.writeValueAsString(request)));
    }

    // -------------------- Activation --------------------

    @When("I set the active status of trainer {string} to {string}")
    public void setActiveStatus(String username, String active) throws Exception {
        ActivateUserRequest request = new ActivateUserRequest(Boolean.parseBoolean(active));

        performAuthenticated(patch("/api/v1/trainers/{username}/activate", username).content(objectMapper.writeValueAsString(request)));
    }

    @Then("trainer {string} should be active")
    public void verifyTrainerActive(String username) {
        assertThat(trainerService.getTrainerByUsername(username).getIsActive()).isTrue();
    }

    @Then("trainer {string} should be inactive")
    public void verifyTrainerInactive(String username) {
        assertThat(trainerService.getTrainerByUsername(username).getIsActive()).isFalse();
    }

    // -------------------- Training history --------------------

    @When("I request trainings for trainer {string} from {string} to {string}")
    public void getTrainingsInRange(String username, String from, String to) throws Exception {
        performAuthenticated(
                get("/api/v1/trainers/{username}/trainings", username)
                        .param("fromDate", from)
                        .param("toDate", to)
        );
    }

    @When("I request trainings for trainer {string} filtered by trainee first name {string} only")
    public void getTrainingsWithIncompletePair(String username, String traineeFirstName) throws Exception {
        performAuthenticated(
                get("/api/v1/trainers/{username}/trainings", username)
                        .param("traineeFirstName", traineeFirstName)
        );
    }

    // -------------------- Helpers --------------------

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
}
