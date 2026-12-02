package com.allinedu.gateway.provider;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Configuración tipada y validada del proveedor (Lab: @ConfigurationProperties).
 * Si un valor no cumple, Spring no arranca: mejor fallar temprano que descubrirlo
 * cuando un docente está preparando su unidad.
 */
@Validated
@ConfigurationProperties(prefix = "llm.gemini")
public record GeminiProperties(
        @NotBlank String baseUrl,
        String apiKey,
        List<String> models,
        @NotNull Duration connectTimeout,
        @NotNull Duration readTimeout,
        @Min(0) int retryMaxRetries,
        @Min(0) long retryDelayMs,
        @DecimalMin("1.0") double retryMultiplier,
        @Min(1) int maxConcurrency) {

    public GeminiProperties {
        apiKey = apiKey == null ? "" : apiKey.strip();
        models = models == null ? List.of() : models.stream()
                .map(String::strip)
                .filter(model -> !model.isEmpty())
                .toList();
    }

    /** Sin clave o sin modelos no se puede generar: el core mostrará "no configurada". */
    public boolean isConfigured() {
        return !apiKey.isBlank() && !models.isEmpty();
    }
}
