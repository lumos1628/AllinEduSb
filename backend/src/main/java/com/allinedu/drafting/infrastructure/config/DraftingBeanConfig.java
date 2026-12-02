package com.allinedu.drafting.infrastructure.config;

import com.allinedu.drafting.application.DraftService;
import com.allinedu.drafting.domain.port.in.DraftUseCase;
import com.allinedu.drafting.domain.port.out.BackgroundTaskPort;
import com.allinedu.drafting.domain.port.out.DraftJobStorePort;
import com.allinedu.drafting.domain.port.out.DraftRepositoryPort;
import com.allinedu.drafting.domain.port.out.DraftSavePort;
import com.allinedu.drafting.domain.port.out.PlanningSessionPort;
import com.allinedu.drafting.domain.port.out.SessionDraftGeneratorPort;
import com.allinedu.drafting.infrastructure.adapter.out.llm.LlmGatewayClient;
import com.allinedu.drafting.infrastructure.adapter.out.llm.LlmGatewayDraftGenerator;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.support.RestClientHttpServiceGroupConfigurer;
import org.springframework.web.service.registry.ImportHttpServices;

/**
 * Crea el service del telar con Java puro y registra el cliente HTTP declarativo del
 * llm-gateway (@ImportHttpServices). El group configurer pone URL y timeouts propios.
 */
@Configuration
@ImportHttpServices(group = "llm-gateway", types = LlmGatewayClient.class)
class DraftingBeanConfig {

    static final String LLM_GATEWAY_GROUP = "llm-gateway";

    @Bean
    DraftUseCase draftUseCase(DraftRepositoryPort repository, DraftSavePort savePort,
                              SessionDraftGeneratorPort generator, DraftJobStorePort jobs,
                              BackgroundTaskPort background, PlanningSessionPort planning) {
        return new DraftService(repository, savePort, generator, jobs, background, planning);
    }

    @Bean
    RestClientHttpServiceGroupConfigurer llmGatewayGroupConfigurer(LlmGatewayProperties properties) {
        return groups -> groups.filterByName(LLM_GATEWAY_GROUP).forEachClient((group, builder) -> {
            SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(properties.connectTimeout());
            factory.setReadTimeout(properties.readTimeout());
            builder.baseUrl(properties.url()).requestFactory(factory);
        });
    }

    @Bean
    SessionDraftGeneratorPort sessionDraftGenerator(LlmGatewayClient client, MeterRegistry meters) {
        return new LlmGatewayDraftGenerator(client, meters);
    }
}
