package com.allinedu.planning.infrastructure.adapter.out.school;

import com.allinedu.planning.domain.port.out.TeacherSectionsPort;
import com.allinedu.school.domain.port.in.SectionUseCase;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
class SchoolTeacherSectionsAdapter implements TeacherSectionsPort {

    private final SectionUseCase sections;

    SchoolTeacherSectionsAdapter(SectionUseCase sections) {
        this.sections = sections;
    }

    @Override
    public List<Long> assignedSectionIds(Long teacherId) {
        return sections.mySections(teacherId).stream()
                .map(section -> section.id())
                .toList();
    }
}
