package com.allinedu.assistant.infrastructure.config;

import com.allinedu.assistant.application.AssistantService;
import com.allinedu.assistant.domain.port.in.AssistantUseCase;
import com.allinedu.assistant.domain.port.out.MascotaPort;
import com.allinedu.assistant.infrastructure.adapter.out.mascota.MascotaClient;
import com.allinedu.assistant.infrastructure.adapter.out.mascota.MascotaHttpAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.support.RestClientHttpServiceGroupConfigurer;
import org.springframework.web.service.registry.ImportHttpServices;

/**
 * Crea el service de la mascota con Java puro y registra su cliente HTTP declarativo.
 * El group "mascota" tiene URL y timeouts propios, separados del llm-gateway.
 */
@Configuration
@ImportHttpServices(group = "mascota", types = MascotaClient.class)
class AssistantBeanConfig {

    static final String MASCOTA_GROUP = "mascota";

    @Bean
    AssistantUseCase assistantUseCase(MascotaPort mascota) {
        return new AssistantService(mascota);
    }

    @Bean
    RestClientHttpServiceGroupConfigurer mascotaGroupConfigurer(MascotaProperties properties) {
        return groups -> groups.filterByName(MASCOTA_GROUP).forEachClient((group, builder) -> {
            SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(properties.connectTimeout());
            factory.setReadTimeout(properties.readTimeout());
            builder.baseUrl(properties.url()).requestFactory(factory);
        });
    }

    @Bean
    MascotaPort mascotaHttpAdapter(MascotaClient client) {
        return new MascotaHttpAdapter(client);
    }
}
