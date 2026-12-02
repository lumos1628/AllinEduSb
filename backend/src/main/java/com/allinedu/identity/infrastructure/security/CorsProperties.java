package com.allinedu.identity.infrastructure.security;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Orígenes que pueden llamar a la API desde el navegador (allinedu.cors.allowed-origins, separados por comas). */
@ConfigurationProperties("allinedu.cors")
public record CorsProperties(List<String> allowedOrigins) {

    public CorsProperties {
        allowedOrigins = allowedOrigins == null ? List.of() : allowedOrigins.stream().map(String::strip).toList();
    }
}
