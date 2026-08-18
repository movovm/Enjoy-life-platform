package com.hmdp.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Data
@Component
@ConfigurationProperties(prefix = "hmdp.ai")
public class AiProperties {
    private boolean enabled;
    private String apiKey;
    private String baseUrl;
    private String modelName;
    private Duration memoryTtl = Duration.ofDays(1);
}

