package io.github.george_al3xander.apigateway.config;

import io.github.common.auth.jwt.JwtUtil;
import io.github.common.config.JwtProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class MainConfig {
    private final JwtProperties jwtProperties;

    @Bean
    public JwtUtil jwtUtil() {
        return new JwtUtil(
                jwtProperties.getSecret(),
                jwtProperties.getExpiration()
        );
    }
}
