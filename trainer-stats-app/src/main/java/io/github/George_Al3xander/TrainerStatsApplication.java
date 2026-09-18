package io.github.George_Al3xander;

import io.github.common.config.InternalApiKeyProperties;
import io.github.common.config.JwtProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties({JwtProperties.class, InternalApiKeyProperties.class})
public class TrainerStatsApplication {

    public static void main(String[] args) {
        SpringApplication.run(TrainerStatsApplication.class, args);
    }

}
