package io.github.George_Al3xander.config;

import io.github.common.auth.jwt.JwtUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Duration;

@Configuration
@EnableAspectJAutoProxy
@EnableScheduling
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
