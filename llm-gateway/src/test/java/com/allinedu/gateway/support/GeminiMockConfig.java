package com.allinedu.gateway.support;

import com.allinedu.gateway.provider.GeminiProperties;
import com.allinedu.gateway.provider.GeminiProvider;
import com.allinedu.gateway.provider.LlmProvider;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/**
 * Sustituye el cliente HTTP real por MockRestServiceServer. El proveedor sigue
 * siendo GeminiProvider y pasa por el mismo proxy de @Retryable/@ConcurrencyLimit
 * que en producción.
 */
@TestConfiguration(proxyBeanMethods = false)
public class GeminiMockConfig {

    @Bean
    @Primary
    RestClient.Builder mockRestClientBuilder() {
        return RestClient.builder();
    }

    @Bean
    MockRestServiceServer mockRestServiceServer(RestClient.Builder builder) {
        return MockRestServiceServer.bindTo(builder).build();
    }

    @Bean
    @Primary
    LlmProvider mockGeminiProvider(
            GeminiProperties properties, RestClient.Builder builder, MockRestServiceServer server) {
        RestClient client = builder.clone()
                .baseUrl(properties.baseUrl())
                .build();
        return new GeminiProvider(properties, client);
    }
}
