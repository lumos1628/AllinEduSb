package com.allinedu.school.infrastructure.config;

import com.allinedu.school.application.SectionService;
import com.allinedu.school.application.StudentService;
import com.allinedu.school.domain.port.in.SectionUseCase;
import com.allinedu.school.domain.port.in.StudentUseCase;
import com.allinedu.school.domain.port.out.SectionRepositoryPort;
import com.allinedu.school.domain.port.out.StudentRepositoryPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class SchoolBeanConfig {

    @Bean
    SectionUseCase sectionUseCase(SectionRepositoryPort sections) {
        return new SectionService(sections);
    }

    @Bean
    StudentUseCase studentUseCase(SectionRepositoryPort sections, StudentRepositoryPort students) {
        return new StudentService(sections, students);
    }
}
