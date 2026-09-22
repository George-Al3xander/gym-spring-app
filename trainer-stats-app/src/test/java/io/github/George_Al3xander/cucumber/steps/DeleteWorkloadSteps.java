package io.github.George_Al3xander.cucumber.steps;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.github.common.config.InternalApiKeyProperties;
import io.github.common.dto.trainer.TrainerWorkloadRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;


public class DeleteWorkloadSteps {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private WorkloadTestContext testContext;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private InternalApiKeyProperties apiKeyProperties;

    @When("I delete a workload of {int} seconds for trainer {string} in {monthYear}")
    public void deleteWorkload(int duration, String username, LocalDate date) throws Exception {
        TrainerWorkloadRequest request = generateWorkloadRequest(username, date, duration);

        testContext.setResult(
                mockMvc.perform(
                                baseRequest(post("/trainer/workload")
                                        .content(objectMapper.writeValueAsString(request)))
                        )
                        .andReturn()
        );
    }

    @When("I delete a workload of {int} seconds for trainer {string} in {monthYear} without authentication")
    public void deleteWorkloadWithoutAuth(int duration, String username, LocalDate date) throws Exception {
        TrainerWorkloadRequest request = generateWorkloadRequest(username, date, duration);

        testContext.setResult(
                mockMvc.perform(
                                post("/trainer/workload")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(objectMapper.writeValueAsString(request))
                        )
                        .andReturn()
        );
    }

    @Then("the response should contain error message {string}")
    public void verifyErrorMessage(String expectedMessage) throws Exception {
        assertThat(testContext.getResult().getResponse().getContentAsString())
                .as("Expected error response to contain message: %s", expectedMessage)
                .contains(expectedMessage);
    }

    private RequestBuilder baseRequest(MockHttpServletRequestBuilder builder) {
        Authentication authentication =
                new UsernamePasswordAuthenticationToken(
                        "tester",
                        null,
                        List.of(new SimpleGrantedAuthority("INTERNAL_SERVICE"))
                );

        return builder
                .header(apiKeyProperties.getHeader(), apiKeyProperties.getValue())
                .with(authentication(authentication))
                .contentType(MediaType.APPLICATION_JSON);
    }

    private static TrainerWorkloadRequest generateWorkloadRequest(String username, LocalDate date, int duration) {
        return new TrainerWorkloadRequest(
                "some-id",
                username,
                "John",
                "Doe",
                true,
                LocalDateTime.of(date, LocalTime.of(0, 0)),
                duration,
                TrainerWorkloadRequest.ActionType.DELETE
        );
    }
}