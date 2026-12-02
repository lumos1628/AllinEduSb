package com.allinedu.drafting.infrastructure.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** URL y timeouts del microservicio llm-gateway. La lectura es mayor que la del gateway. */
@Validated
@ConfigurationProperties(prefix = "allinedu.llm-gateway")
public record LlmGatewayProperties(
        @NotBlank String url,
        @NotNull Duration connectTimeout,
        @NotNull Duration readTimeout) {
}
