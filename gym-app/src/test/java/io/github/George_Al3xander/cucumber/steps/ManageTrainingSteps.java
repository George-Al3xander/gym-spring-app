package io.github.George_Al3xander.cucumber.steps;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.github.George_Al3xander.dto.training.AddTrainingRequest;
import io.github.George_Al3xander.model.TrainingType;
import io.github.common.config.InternalApiKeyProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

public class ManageTrainingSteps {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private InternalApiKeyProperties apiKeyProperties;

    @Autowired
    private GymApiTestContext context;

    @When("I add a training named {string} of type {string} on {string} lasting {int} seconds between trainee {string} and trainer {string}")
    public void addTraining(
            String trainingName,
            String trainingType,
            String date,
            int duration,
            String traineeUsername,
            String trainerUsername
    ) throws Exception {
        AddTrainingRequest request = buildRequest(traineeUsername, trainerUsername, trainingType, trainingName, date, duration);

        performAuthenticated(post("/api/v1/trainings").content(objectMapper.writeValueAsString(request)));
    }

    @When("I add a training named {string} of type {string} on {string} lasting {int} seconds between trainee {string} and trainer {string} without providing the internal API key")
    public void addTrainingWithoutApiKey(
            String trainingName,
            String trainingType,
            String date,
            int duration,
            String traineeUsername,
            String trainerUsername
    ) throws Exception {
        AddTrainingRequest request = buildRequest(traineeUsername, trainerUsername, trainingType, trainingName, date, duration);

        context.setResult(
                mockMvc.perform(
                                post("/api/v1/trainings")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(objectMapper.writeValueAsString(request))
                        )
                        .andReturn()
        );
    }

    @When("I attempt to add a training without a trainee username for trainer {string} of type {string}")
    public void addTrainingWithoutTraineeUsername(String trainerUsername, String trainingType) throws Exception {
        AddTrainingRequest request = buildRequest(null, trainerUsername, trainingType, "Some Training", "2026-08-10T09:00:00", 1800);

        performAuthenticated(post("/api/v1/trainings").content(objectMapper.writeValueAsString(request)));
    }

    @When("I attempt to add a training between trainee {string} and trainer {string} of type {string} with a duration of {int} seconds")
    public void addTrainingWithDuration(String traineeUsername, String trainerUsername, String trainingType, int duration) throws Exception {
        AddTrainingRequest request = buildRequest(traineeUsername, trainerUsername, trainingType, "Some Training", "2026-08-10T09:00:00", duration);

        performAuthenticated(post("/api/v1/trainings").content(objectMapper.writeValueAsString(request)));
    }

    @When("I attempt to add a training between trainee {string} and trainer {string} without a training type")
    public void addTrainingWithoutTrainingType(String traineeUsername, String trainerUsername) throws Exception {
        AddTrainingRequest request = new AddTrainingRequest();
        request.setTraineeUsername(traineeUsername);
        request.setTrainerUsername(trainerUsername);
        request.setTrainingName("Some Training");
        request.setTrainingDate(LocalDateTime.parse("2026-08-10T09:00:00"));
        request.setDurationSeconds(1800);

        performAuthenticated(post("/api/v1/trainings").content(objectMapper.writeValueAsString(request)));
    }

    @When("I attempt to add a training between trainee {string} and trainer {string} with a non-existing training type")
    public void addTrainingWithInvalidTrainingType(String traineeUsername, String trainerUsername) throws Exception {
        AddTrainingRequest request = new AddTrainingRequest();
        request.setTraineeUsername(traineeUsername);
        request.setTrainerUsername(trainerUsername);
        request.setTrainingName("Some Training");
        request.setTrainingDate(LocalDateTime.parse("2026-08-10T09:00:00"));
        request.setDurationSeconds(1800);
        request.setTrainingTypeId(999_999L);

        performAuthenticated(post("/api/v1/trainings").content(objectMapper.writeValueAsString(request)));
    }

    @When("I attempt to add a training between a non-existing trainee {string} and trainer {string} of type {string}")
    public void addTrainingWithInvalidTrainee(String traineeUsername, String trainerUsername, String trainingType) throws Exception {
        AddTrainingRequest request = buildRequest(traineeUsername, trainerUsername, trainingType, "Some Training", "2026-08-10T09:00:00", 1800);

        performAuthenticated(post("/api/v1/trainings").content(objectMapper.writeValueAsString(request)));
    }

    @When("I attempt to add a training between trainee {string} and a non-existing trainer {string} of type {string}")
    public void addTrainingWithInvalidTrainer(String traineeUsername, String trainerUsername, String trainingType) throws Exception {
        AddTrainingRequest request = buildRequest(traineeUsername, trainerUsername, trainingType, "Some Training", "2026-08-10T09:00:00", 1800);

        performAuthenticated(post("/api/v1/trainings").content(objectMapper.writeValueAsString(request)));
    }

    @Then("trainee {string} should have exactly {int} training named {string}")
    public void verifyTraineeTraining(String username, int count, String trainingName) throws Exception {
        performAuthenticated(get("/api/v1/trainees/{username}/trainings", username));

        assertThat(context.getResult().getResponse().getStatus()).isEqualTo(200);

        List<Map<String, Object>> trainings = objectMapper.readValue(
                context.getResult().getResponse().getContentAsString(), new TypeReference<>() {
                }
        );

        assertThat(trainings).hasSize(count);
        assertThat(trainings).extracting(t -> t.get("trainingName")).contains(trainingName);
    }

    private AddTrainingRequest buildRequest(
            String traineeUsername,
            String trainerUsername,
            String trainingTypeName,
            String trainingName,
            String date,
            int duration
    ) {
        AddTrainingRequest request = new AddTrainingRequest();
        request.setTraineeUsername(traineeUsername);
        request.setTrainerUsername(trainerUsername);
        request.setTrainingName(trainingName);
        request.setTrainingDate(LocalDateTime.parse(date));
        request.setDurationSeconds(duration);

        TrainingType type = context.getTrainingTypesByName().get(trainingTypeName);
        if (type != null) {
            request.setTrainingTypeId(type.getId());
        }

        return request;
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
}
