package com.allinedu.assistant.infrastructure.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** URL y timeouts del microservicio de la mascota. */
@Validated
@ConfigurationProperties(prefix = "allinedu.mascota")
public record MascotaProperties(
        @NotBlank String url,
        @NotNull Duration connectTimeout,
        @NotNull Duration readTimeout) {
}
