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
    private WorkloadTestContext testContext;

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

    @When("I request the workload for trainer {string} without any credentials")
    public void requestWithoutCredentials(String username) throws Exception {
        testContext.setResult(
                mockMvc.perform(get("/trainer/workload/{username}", username))
                        .andReturn()
        );
    }

    @When("I request the workload for trainer {string} with an invalid internal API key")
    public void requestWithInvalidApiKey(String username) throws Exception {
        testContext.setResult(
                mockMvc.perform(
                                get("/trainer/workload/{username}", username)
                                        .header(apiKeyProperties.getHeader(), "wrong-api-key-value")
                        )
                        .andReturn()
        );
    }

    @When("I request the workload for trainer {string} with a blank internal API key")
    public void requestWithBlankApiKey(String username) throws Exception {
        testContext.setResult(
                mockMvc.perform(
                                get("/trainer/workload/{username}", username)
                                        .header(apiKeyProperties.getHeader(), "")
                        )
                        .andReturn()
        );
    }

    @When("I request the workload for trainer {string} with a valid internal API key")
    public void requestWithValidApiKey(String username) throws Exception {
        testContext.setResult(
                mockMvc.perform(
                                get("/trainer/workload/{username}", username)
                                        .header(apiKeyProperties.getHeader(), apiKeyProperties.getValue())
                        )
                        .andReturn()
        );
    }

    @When("I request the workload for trainer {string} using only the JWT token")
    public void requestWithJwtOnly(String username) throws Exception {
        testContext.setResult(
                mockMvc.perform(
                                get("/trainer/workload/{username}", username)
                                        .header("Authorization", "Bearer " + currentJwt)
                        )
                        .andReturn()
        );
    }

    @When("I request the workload for trainer {string} with a valid internal API key and the JWT token")
    public void requestWithApiKeyAndJwt(String username) throws Exception {
        testContext.setResult(
                mockMvc.perform(
                                get("/trainer/workload/{username}", username)
                                        .header(apiKeyProperties.getHeader(), apiKeyProperties.getValue())
                                        .header("Authorization", "Bearer " + currentJwt)
                        )
                        .andReturn()
        );
    }

    @When("I request the actuator health endpoint without any credentials")
    public void requestActuatorWithoutCredentials() throws Exception {
        testContext.setResult(
                mockMvc.perform(get("/actuator/health"))
                        .andReturn()
        );
    }

    private String generateToken(String username, Duration validity) {
        JwtUtil jwtUtil = new JwtUtil(jwtProperties.getSecret(), validity);

        return jwtUtil.generateToken(username);
    }
}
