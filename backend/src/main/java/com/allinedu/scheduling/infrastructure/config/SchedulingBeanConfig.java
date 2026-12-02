package com.allinedu.scheduling.infrastructure.config;

import com.allinedu.scheduling.application.ClassOutcomeService;
import com.allinedu.scheduling.application.PrepareClassService;
import com.allinedu.scheduling.application.RescheduleService;
import com.allinedu.scheduling.application.SlotService;
import com.allinedu.scheduling.application.WeekService;
import com.allinedu.scheduling.domain.port.in.ClassOutcomeUseCase;
import com.allinedu.scheduling.domain.port.in.PrepareClassUseCase;
import com.allinedu.scheduling.domain.port.in.RescheduleUseCase;
import com.allinedu.scheduling.domain.port.in.SlotUseCase;
import com.allinedu.scheduling.domain.port.in.WeekUseCase;
import com.allinedu.scheduling.domain.port.out.ClassOutcomePort;
import com.allinedu.scheduling.domain.port.out.ClassSessionPort;
import com.allinedu.scheduling.domain.port.out.RescheduleRepositoryPort;
import com.allinedu.scheduling.domain.port.out.ScheduleReadPort;
import com.allinedu.scheduling.domain.port.out.SectionAccessPort;
import com.allinedu.scheduling.domain.port.out.UnitPlanPort;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class SchedulingBeanConfig {

    @Bean
    WeekUseCase weekUseCase(SectionAccessPort sections, ScheduleReadPort schedule, UnitPlanPort units,
                            Clock clock) {
        return new WeekService(sections, schedule, units, clock);
    }

    @Bean
    SlotUseCase slotUseCase(SectionAccessPort sections, ScheduleReadPort schedule, UnitPlanPort units,
                            Clock clock) {
        return new SlotService(sections, schedule, units, clock);
    }

    @Bean
    PrepareClassUseCase prepareClassUseCase(SectionAccessPort sections, ScheduleReadPort schedule,
                                            UnitPlanPort units, ClassSessionPort sessions,
                                            ClassOutcomePort outcomes, Clock clock) {
        return new PrepareClassService(sections, schedule, units, sessions, outcomes, clock);
    }

    @Bean
    ClassOutcomeUseCase classOutcomeUseCase(SectionAccessPort sections, ScheduleReadPort schedule,
                                            ClassOutcomePort outcomes, Clock clock) {
        return new ClassOutcomeService(sections, schedule, outcomes, clock);
    }

    /**
     * El service NO se registra como bean: si lo fuera, habría dos RescheduleUseCase y cualquiera
     * que lo inyecte con otro nombre recibiría la versión sin transacción. Solo existe el decorador.
     */
    @Bean
    RescheduleUseCase rescheduleUseCase(SectionAccessPort sections, ScheduleReadPort schedule,
                                        UnitPlanPort units, RescheduleRepositoryPort reschedules,
                                        ClassSessionPort sessions, Clock clock) {
        return new TransactionalRescheduleUseCase(
                new RescheduleService(sections, schedule, units, reschedules, sessions, clock));
    }
}
