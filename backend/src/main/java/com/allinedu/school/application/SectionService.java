package com.allinedu.school.application;

import com.allinedu.school.domain.model.Section;
import com.allinedu.school.domain.port.in.SectionUseCase;
import com.allinedu.school.domain.port.out.SectionRepositoryPort;
import com.allinedu.shared.domain.exception.NotFoundException;
import java.util.List;

public class SectionService implements SectionUseCase {

    private final SectionRepositoryPort sections;

    public SectionService(SectionRepositoryPort sections) {
        this.sections = sections;
    }

    @Override
    public List<Section> mySections(Long teacherId) {
        return sections.findByTeacherId(teacherId);
    }

    @Override
    public Section requireAssigned(Long teacherId, Long sectionId) {
        return sections.findAssignedToTeacher(teacherId, sectionId)
                .orElseThrow(() -> new NotFoundException("Sección no encontrada o no asignada"));
    }
}
