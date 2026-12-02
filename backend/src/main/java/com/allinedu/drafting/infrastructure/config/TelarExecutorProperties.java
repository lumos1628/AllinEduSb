package com.allinedu.drafting.infrastructure.config;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Executor de la preparación en lote: una o dos generaciones a la vez y cola chica,
 * para no saturar el plan gratuito. Al apagar espera las tareas en curso.
 */
@Validated
@ConfigurationProperties(prefix = "allinedu.telar.executor")
public record TelarExecutorProperties(
        @Min(1) int coreSize,
        @Min(1) int maxSize,
        @Min(0) int queueCapacity,
        @Min(0) int awaitTerminationSeconds) {
}
