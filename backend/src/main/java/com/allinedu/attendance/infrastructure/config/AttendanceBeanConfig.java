package com.allinedu.attendance.infrastructure.config;

import com.allinedu.attendance.application.AttendanceService;
import com.allinedu.attendance.domain.port.in.AttendanceUseCase;
import com.allinedu.attendance.domain.port.out.AttendanceRepositoryPort;
import com.allinedu.attendance.domain.port.out.SectionRosterPort;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class AttendanceBeanConfig {

    @Bean
    AttendanceUseCase attendanceUseCase(AttendanceRepositoryPort repository, SectionRosterPort roster,
                                        Clock clock) {
        return new AttendanceService(repository, roster, clock);
    }
}
