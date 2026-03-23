package com.github.accessreport.config;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "github")
public record GitHubProperties(
        String token,
        String apiBaseUrl,
        @Min(1) int maxParallelRequests
) {
}
