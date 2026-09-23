package io.github.George_Al3xander.cucumber.steps;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import io.github.common.auth.jwt.JwtUtil;
import io.github.common.config.InternalApiKeyProperties;
import io.github.common.config.JwtProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

public class AuthSteps {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private GymApiTestContext context;

    @Autowired
    private InternalApiKeyProperties apiKeyProperties;

    @Autowired
    private JwtProperties jwtProperties;

    private String currentJwt;

    @Given("a valid JWT token exists for user {string}")
    public void generateValidJwt(String username) {
        currentJwt = generateToken(username, jwtProperties.getExpiration());
    }

    @Given("an expired JWT token exists for user {string}")
    public void generateExpiredJwt(String username) {
        currentJwt = generateToken(username, Duration.ofSeconds(-10));
    }

    @Given("a malformed JWT token exists")
    public void setMalformedJwt() {
        currentJwt = "this.is.not.a.valid.jwt";
    }

    @When("I request the list of training types without any credentials")
    public void requestWithoutCredentials() throws Exception {
        context.setResult(mockMvc.perform(get("/api/v1/training-types")).andReturn());
    }

    @When("I request the list of training types with an invalid internal API key")
    public void requestWithInvalidApiKey() throws Exception {
        context.setResult(
                mockMvc.perform(
                                get("/api/v1/training-types")
                                        .header(apiKeyProperties.getHeader(), "wrong-api-key-value")
                        )
                        .andReturn()
        );
    }

    @When("I request the list of training types with a blank internal API key")
    public void requestWithBlankApiKey() throws Exception {
        context.setResult(
                mockMvc.perform(
                                get("/api/v1/training-types")
                                        .header(apiKeyProperties.getHeader(), "")
                        )
                        .andReturn()
        );
    }

    @When("I request the list of training types with a valid internal API key")
    public void requestWithValidApiKey() throws Exception {
        context.setResult(
                mockMvc.perform(
                                get("/api/v1/training-types")
                                        .header(apiKeyProperties.getHeader(), apiKeyProperties.getValue())
                        )
                        .andReturn()
        );
    }

    @When("I request the list of training types using only the JWT token")
    public void requestWithJwtOnly() throws Exception {
        context.setResult(
                mockMvc.perform(
                                get("/api/v1/training-types")
                                        .header("Authorization", "Bearer " + currentJwt)
                        )
                        .andReturn()
        );
    }

    @When("I request the list of training types with a valid internal API key and the JWT token")
    public void requestWithApiKeyAndJwt() throws Exception {
        context.setResult(
                mockMvc.perform(
                                get("/api/v1/training-types")
                                        .header(apiKeyProperties.getHeader(), apiKeyProperties.getValue())
                                        .header("Authorization", "Bearer " + currentJwt)
                        )
                        .andReturn()
        );
    }

    @When("I request the swagger api docs without any credentials")
    public void requestApiDocsWithoutCredentials() throws Exception {
        context.setResult(mockMvc.perform(get("/v3/api-docs")).andReturn());
    }

    private String generateToken(String username, Duration validity) {
        JwtUtil jwtUtil = new JwtUtil(jwtProperties.getSecret(), validity);

        return jwtUtil.generateToken(username);
    }
}