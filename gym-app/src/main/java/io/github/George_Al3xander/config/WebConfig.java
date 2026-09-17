package io.github.George_Al3xander.config;

import io.github.George_Al3xander.auth.UsernameAuthorizationInterceptor;
import io.github.George_Al3xander.client.TrainerStatsClient;
import io.github.George_Al3xander.logging.RestLoggingInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.accept.ApiVersionParser;
import org.springframework.web.servlet.config.annotation.ApiVersionConfigurer;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@EnableFeignClients(basePackageClasses = TrainerStatsClient.class)
@ComponentScan("io.github.George_Al3xander.controller")
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    @Value("${app.cors.allowed-origins}")
    private String[] allowedOrigins;

    private final RestLoggingInterceptor restLoggingInterceptor;
    private final UsernameAuthorizationInterceptor usernameAuthorizationInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(restLoggingInterceptor);
        registry.addInterceptor(usernameAuthorizationInterceptor)
                .addPathPatterns("/trainees/**")
                .addPathPatterns("/trainers/**");
    }

    @Bean
    public WebMvcConfigurer webMvcConfigurer() {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                registry.addMapping("/**")
                        .allowedOrigins(allowedOrigins)
                        .allowedMethods("GET", "POST", "PUT", "DELETE")
                        .allowedHeaders("Content-Type", "Authorization")
                        .allowCredentials(true);
            }
        };
    }

    @Override
    public void configureApiVersioning(ApiVersionConfigurer configurer) {
        configurer
                .addSupportedVersions("1.0", "2.0")
                .setDefaultVersion("1.0")
                .usePathSegment(1);

    }

    @Bean
    public ApiVersionParser apiVersionParser() {
        return version -> {
            if (version.startsWith("v") || version.startsWith("V")) {
                version = version.substring(1);
            }

            if (!version.contains(".")) {
                version += ".0";
            }

            return version;
        };
    }
}