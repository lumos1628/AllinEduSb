package com.allinedu.planning.infrastructure.config;

import com.allinedu.planning.application.ClassSessionService;
import com.allinedu.planning.application.GeneratedContentService;
import com.allinedu.planning.application.SessionService;
import com.allinedu.planning.application.UnitAccessPolicy;
import com.allinedu.planning.application.UnitCalendarService;
import com.allinedu.planning.application.UnitService;
import com.allinedu.planning.domain.port.in.ClassSessionUseCase;
import com.allinedu.planning.domain.port.in.GeneratedContentUseCase;
import com.allinedu.planning.domain.port.in.SessionUseCase;
import com.allinedu.planning.domain.port.in.UnitCalendarUseCase;
import com.allinedu.planning.domain.port.in.UnitUseCase;
import com.allinedu.planning.domain.port.out.ClassSessionRepositoryPort;
import com.allinedu.planning.domain.port.out.GeneratedContentRepositoryPort;
import com.allinedu.planning.domain.port.out.SessionRepositoryPort;
import com.allinedu.planning.domain.port.out.TeacherSectionsPort;
import com.allinedu.planning.domain.port.out.UnitCalendarRepositoryPort;
import com.allinedu.planning.domain.port.out.UnitRepositoryPort;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class PlanningBeanConfig {

    @Bean
    UnitAccessPolicy unitAccessPolicy(UnitRepositoryPort units, TeacherSectionsPort teacherSections) {
        return new UnitAccessPolicy(units, teacherSections);
    }

    @Bean
    GeneratedContentUseCase generatedContentUseCase(GeneratedContentRepositoryPort repository) {
        return new GeneratedContentService(repository);
    }

    @Bean
    UnitUseCase unitUseCase(UnitRepositoryPort units, UnitAccessPolicy access) {
        return new UnitService(units, access);
    }

    @Bean
    SessionUseCase sessionUseCase(SessionRepositoryPort sessions, UnitAccessPolicy access, Clock clock) {
        return new SessionService(sessions, access, clock);
    }

    @Bean
    UnitCalendarUseCase unitCalendarUseCase(UnitCalendarRepositoryPort calendar) {
        return new UnitCalendarService(calendar);
    }

    @Bean
    ClassSessionUseCase classSessionUseCase(ClassSessionRepositoryPort sessions) {
        return new ClassSessionService(sessions);
    }
}
