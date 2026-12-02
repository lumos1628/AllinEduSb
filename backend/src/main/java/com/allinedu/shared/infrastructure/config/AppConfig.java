package com.allinedu.shared.infrastructure.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.resilience.annotation.EnableResilientMethods;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Activa las funcionalidades transversales de Spring que usan los módulos:
 * auditoría JPA (@CreatedDate), cache (@Cacheable), tareas asíncronas (@Async),
 * tareas programadas (@Scheduled) y reintentos (@Retryable).
 */
@Configuration
@EnableJpaAuditing
@EnableCaching
@EnableAsync
@EnableScheduling
@EnableResilientMethods
public class AppConfig {

    public static final ZoneId ZONA_PERU = ZoneId.of("America/Lima");

    /**
     * Reloj del sistema. Los services lo reciben por constructor en vez de llamar a
     * LocalDate.now(), así los tests pueden fijar la fecha ("hoy") sin trucos.
     */
    @Bean
    Clock reloj() {
        return Clock.system(ZONA_PERU);
    }
}
