package io.github.George_Al3xander.cucumber.config;

import io.github.George_Al3xander.service.TrainerWorkloadPublisher;
import org.mockito.Mockito;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@TestConfiguration
public class TestJmsConfig {

    @Bean
    @Primary
    public TrainerWorkloadPublisher trainerWorkloadPublisher() {
        return Mockito.mock(TrainerWorkloadPublisher.class);
    }
}