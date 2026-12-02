package com.allinedu.gateway.config;

import com.allinedu.gateway.provider.GeminiProperties;
import com.allinedu.gateway.provider.GeminiProvider;
import com.allinedu.gateway.provider.LlmProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.resilience.annotation.EnableResilientMethods;
import org.springframework.web.client.RestClient;

/**
 * Configuración del gateway. @EnableResilientMethods activa los proxies de
 * @Retryable y @ConcurrencyLimit (Spring Framework 7); sin esta anotación las
 * anotaciones del proveedor se ignorarían.
 */
@Configuration
@EnableResilientMethods
public class GatewayConfig {

    /** Timeouts explícitos (conexión 5 s, lectura 60 s) configurables por propiedad. */
    @Bean
    RestClient geminiRestClient(RestClient.Builder builder, GeminiProperties properties) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(properties.connectTimeout());
        factory.setReadTimeout(properties.readTimeout());
        return builder.clone()
                .baseUrl(properties.baseUrl())
                .requestFactory(factory)
                .build();
    }

    /** Único punto de reemplazo del proveedor: si mañana no es Gemini, cambia este bean. */
    @Bean
    @ConditionalOnMissingBean(LlmProvider.class)
    LlmProvider geminiProvider(GeminiProperties properties, RestClient geminiRestClient) {
        return new GeminiProvider(properties, geminiRestClient);
    }

    /**
     * HealthIndicator propio, sin llamar a Gemini (no gasta cuota en cada chequeo):
     * UP si hay clave y modelos; OUT_OF_SERVICE si falta configuración.
     */
    @Bean
    HealthIndicator geminiHealthIndicator(GeminiProperties properties) {
        return () -> properties.isConfigured()
                ? Health.up()
                        .withDetail("provider", "gemini")
                        .withDetail("models", properties.models())
                        .build()
                : Health.outOfService()
                        .withDetail("provider", "gemini")
                        .withDetail("reason", "Falta GEMINI_KEY o la lista de modelos")
                        .build();
    }
}
