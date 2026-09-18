package io.github.George_Al3xander.config;

import io.github.common.auth.InternalApiKeyFilter;
import io.github.common.auth.jwt.JwtRequestFilter;
import io.github.common.config.InternalApiKeyProperties;
import io.github.common.config.JwtProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class WebSecurityConfig {

    private final JwtProperties jwtProperties;
    private final InternalApiKeyProperties internalApiKeyProperties;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(requests ->
                        requests
                                .requestMatchers(
                                        "/swagger-ui/**",
                                        "/swagger-resources/**",
                                        "/v2/api-docs/**",
                                        "/v3/api-docs/**",
                                        "/actuator/**"
                                ).permitAll()
                                .anyRequest().authenticated()
                ).sessionManagement(s ->
                        s.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                .addFilterBefore(
                        new InternalApiKeyFilter(internalApiKeyProperties.getHeader(), internalApiKeyProperties.getValue()),
                        UsernamePasswordAuthenticationFilter.class
                )
                .addFilterBefore(
                        new JwtRequestFilter(jwtProperties.getSecret(), jwtProperties.getExpiration()),
                        InternalApiKeyFilter.class
                );

        return http.build();
    }
}
