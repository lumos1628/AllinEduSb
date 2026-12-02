package com.allinedu.closure.infrastructure.adapter.out.school;

import com.allinedu.closure.domain.port.out.SectionAccessPort;
import com.allinedu.school.domain.port.in.SectionAccessUseCase;
import org.springframework.stereotype.Component;

@Component("closureSchoolSectionAccessAdapter")
class SchoolSectionAccessAdapter implements SectionAccessPort {

    private final SectionAccessUseCase sections;

    SchoolSectionAccessAdapter(SectionAccessUseCase sections) {
        this.sections = sections;
    }

    @Override
    public void requireAssigned(Long teacherId, Long sectionId) {
        sections.requireAssigned(teacherId, sectionId);
    }
}
