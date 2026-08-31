package io.github.leftwilliam.ecommerce.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "app.agent")
public record AgentProperties(
        @NotNull Duration timeout,
        @Min(1) int maxAttempts,
        @NotNull Duration retryBackoff,
        @Min(2) int workerCount
) {
}
