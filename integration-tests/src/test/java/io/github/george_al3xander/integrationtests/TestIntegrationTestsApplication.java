package io.github.george_al3xander.integrationtests;

import org.springframework.boot.SpringApplication;

public class TestIntegrationTestsApplication {

    public static void main(String[] args) {
        SpringApplication.from(IntegrationTestsApplication::main).with(TestcontainersConfiguration.class).run(args);
    }

}
