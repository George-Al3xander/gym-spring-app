package io.github.george_al3xander.apigateway.config;

import io.github.common.auth.jwt.JwtUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
public class MainConfig {
    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration}")
    private Duration expiration;

    @Bean
    public JwtUtil jwtUtil() {
        return new JwtUtil(
                secret,
                expiration
        );
    }
}
