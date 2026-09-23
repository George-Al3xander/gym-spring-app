package io.github.George_Al3xander.cucumber.steps;


import com.fasterxml.jackson.databind.ObjectMapper;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.github.George_Al3xander.dto.TrainingTypeResponse;
import io.github.common.config.InternalApiKeyProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

public class ManageTrainingTypeSteps {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private InternalApiKeyProperties apiKeyProperties;

    @Autowired
    private GymApiTestContext context;

    @When("I request the list of training types")
    public void getTrainingTypes() throws Exception {
        performAuthenticated(get("/api/v1/training-types"));
    }

    @When("I request the list of training types without providing the internal API key")
    public void getTrainingTypesWithoutApiKey() throws Exception {
        context.setResult(mockMvc.perform(get("/api/v1/training-types")).andReturn());
    }

    @Then("the training types response should contain {int} training type")
    @Then("the training types response should contain {int} training types")
    public void verifyTrainingTypesCount(int count) throws Exception {
        List<TrainingTypeResponse> trainingTypes = readResponseList();
        assertThat(trainingTypes).hasSize(count);
    }

    @Then("the training types response should contain a training type named {string}")
    public void verifyTrainingTypesContainsName(String name) throws Exception {
        List<TrainingTypeResponse> trainingTypes = readResponseList();
        assertThat(trainingTypes).extracting(TrainingTypeResponse::getTrainingTypeName).contains(name);
    }

    private List<TrainingTypeResponse> readResponseList() throws Exception {
        return objectMapper.readValue(
                context.getResult().getResponse().getContentAsString(),
                objectMapper.getTypeFactory().constructCollectionType(List.class, TrainingTypeResponse.class)
        );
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