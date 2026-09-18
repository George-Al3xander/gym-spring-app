package io.github.common.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.internal-key")
@Data
public class InternalApiKeyProperties {
    private String header;
    private String value;
}
