package io.github.George_Al3xander.cucumber.steps;

import io.cucumber.spring.ScenarioScope;
import io.github.George_Al3xander.model.TrainingType;
import lombok.Getter;
import lombok.Setter;
import org.springframework.stereotype.Component;
import org.springframework.test.web.servlet.MvcResult;

import java.util.HashMap;
import java.util.Map;


@Component
@ScenarioScope
@Getter
@Setter
public class GymApiTestContext {
    private MvcResult result;
    private final Map<String, TrainingType> trainingTypesByName = new HashMap<>();
    private String lastRegisteredUsername;
    private String lastRegisteredPassword;
}
