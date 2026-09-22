package io.github.George_Al3xander.cucumber.steps;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.github.George_Al3xander.model.MonthWorkload;
import io.github.George_Al3xander.model.TrainerWorkload;
import io.github.George_Al3xander.model.YearWorkload;
import io.github.George_Al3xander.repository.TrainerWorkloadRepository;
import io.github.George_Al3xander.service.TrainerWorkloadService;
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

import static io.github.George_Al3xander.support.WorkloadUtils.findMonthWorkload;
import static io.github.George_Al3xander.support.WorkloadUtils.findYearWorkload;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;


public class AddWorkloadSteps {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private WorkloadTestContext testContext;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private InternalApiKeyProperties apiKeyProperties;

    @Autowired
    private TrainerWorkloadRepository trainerWorkloadRepository;

    @Autowired
    private TrainerWorkloadService trainerWorkloadService;

    @Given("trainer {string} has no workload for {monthYear}")
    public void trainerHasNoWorkload(String username, LocalDate date) {
        try {
            TrainerWorkload trainerWorkload = trainerWorkloadService.getWorkloadByTrainerUsername(username);

            YearWorkload yearWorkload = findYearWorkload(trainerWorkload, date.getYear());

            List<MonthWorkload> remainingMonths = yearWorkload.getMonths()
                    .stream()
                    .filter(month -> month.getMonth() != date.getMonthValue())
                    .toList();

            yearWorkload.setMonths(remainingMonths);

            List<YearWorkload> remainingYears = trainerWorkload.getYears()
                    .stream()
                    .filter(year -> !year.equals(yearWorkload))
                    .toList();

            if (!remainingMonths.isEmpty()) {
                remainingYears = trainerWorkload.getYears();
            }

            trainerWorkload.setYears(remainingYears);

            if (remainingYears.isEmpty()) {
                trainerWorkloadRepository.delete(trainerWorkload);
            } else {
                trainerWorkloadRepository.save(trainerWorkload);
            }

        } catch (RuntimeException ignored) {
        }
    }

    @When("I add a workload of {int} seconds for trainer {string} in {monthYear}")
    public void addWorkload(int duration, String username, LocalDate date) throws Exception {
        TrainerWorkloadRequest request = generateWorkloadRequest(username, date, duration);

        testContext.setResult(
                mockMvc.perform(
                                baseRequest(post("/trainer/workload")
                                        .content(objectMapper.writeValueAsString(request)))
                        )
                        .andReturn()
        );
    }

    @When("I add a workload of {int} seconds for trainer {string} in {monthYear} without authentication")
    public void addWorkloadWithoutAuth(int duration, String username, LocalDate date) throws Exception {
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

    @Then("the workload for trainer {string} should be {int} seconds in {monthYear}")
    public void workloadAddedSuccessfully(String username, int duration, LocalDate date) throws Exception {
        TrainerWorkload trainerWorkload = trainerWorkloadService.getWorkloadByTrainerUsername(username);
        YearWorkload yearWorkload = findYearWorkload(trainerWorkload, date.getYear());
        MonthWorkload monthWorkload = findMonthWorkload(yearWorkload, date.getMonthValue());

        assertThat(monthWorkload.getTrainingSummaryDuration()).isEqualTo(duration);
        assertThat(testContext.getResult().getResponse().getContentAsString())
                .isNotNull();
    }

    @Then("the response status should be {int}")
    public void checkStatus(int statusCode) {
        assertThat(testContext.getResult().getResponse().getStatus())
                .isEqualTo(statusCode);
    }

    @Then("trainer {string} should have no workload for {monthYear}")
    public void verifyNoWorkload(String username, LocalDate date) {
        try {
            TrainerWorkload trainerWorkload =
                    trainerWorkloadService.getWorkloadByTrainerUsername(username);

            boolean monthExists = trainerWorkload.getYears().stream()
                    .filter(year -> year.getYear() == date.getYear())
                    .flatMap(year -> year.getMonths().stream())
                    .anyMatch(month -> month.getMonth() == date.getMonthValue());

            assertThat(monthExists)
                    .as("Expected no workload entry for %s in %d/%d",
                            username, date.getMonthValue(), date.getYear())
                    .isFalse();

        } catch (RuntimeException ignored) {
        }
    }

    @Given("trainer {string} has a workload of {int} seconds for {monthYear}")
    public void trainerHasWorkload(String username, int duration, LocalDate date) {
        TrainerWorkloadRequest workloadRequest = generateWorkloadRequest(username, date, duration);

        trainerWorkloadService.handleTraining(workloadRequest);

        TrainerWorkload trainerWorkload = trainerWorkloadService.getWorkloadByTrainerUsername(username);

        List<YearWorkload> yearWorkloads = trainerWorkload.getYears();

        assertFalse(yearWorkloads.isEmpty());

        yearWorkloads.forEach(y -> {
            if (y.getYear() == date.getYear()) {
                List<MonthWorkload> months = y.getMonths();
                months.forEach(m -> {
                    if (m.getMonth() == date.getMonthValue()) {
                        m.setTrainingSummaryDuration(duration);
                    }
                });
                y.setMonths(months);
            }
        });

        trainerWorkload.setYears(yearWorkloads);
        trainerWorkload = trainerWorkloadRepository.save(trainerWorkload);

        MonthWorkload monthWorkload = findMonthWorkload(findYearWorkload(trainerWorkload, date.getYear()), date.getMonthValue());
        assertEquals(duration, monthWorkload.getTrainingSummaryDuration());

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
                TrainerWorkloadRequest.ActionType.ADD
        );
    }
}