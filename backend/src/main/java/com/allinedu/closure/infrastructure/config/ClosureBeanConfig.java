package com.allinedu.closure.infrastructure.config;

import com.allinedu.closure.application.ClosureService;
import com.allinedu.closure.domain.port.in.ClosureUseCase;
import com.allinedu.closure.domain.port.out.ClosureRepositoryPort;
import com.allinedu.closure.domain.port.out.SectionAccessPort;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ClosureBeanConfig {

    @Bean
    ClosureUseCase closureUseCase(SectionAccessPort sections, ClosureRepositoryPort closures, Clock clock) {
        return new ClosureService(sections, closures, clock);
    }
}
