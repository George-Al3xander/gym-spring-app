package io.github.George_Al3xander.cucumber.steps;

import io.cucumber.spring.ScenarioScope;
import lombok.Getter;
import lombok.Setter;
import org.springframework.stereotype.Component;
import org.springframework.test.web.servlet.MvcResult;

@Setter
@Getter
@Component
@ScenarioScope
public class WorkloadTestContext {
    private MvcResult result;
}