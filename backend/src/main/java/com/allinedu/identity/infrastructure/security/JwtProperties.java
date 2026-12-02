package com.allinedu.identity.infrastructure.security;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Configuración tipada de allinedu.jwt.*. Si la clave es demasiado corta para HS256,
 * la aplicación no arranca (mejor fallar al inicio que emitir tokens débiles).
 */
@Validated
@ConfigurationProperties("allinedu.jwt")
public record JwtProperties(
        @NotNull @Size(min = 32, message = "debe tener al menos 32 caracteres para HS256") String secret,
        @NotNull Duration expiration) {
}
