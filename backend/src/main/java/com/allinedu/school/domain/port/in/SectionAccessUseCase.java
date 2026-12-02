package com.allinedu.school.domain.port.in;

import com.allinedu.school.domain.model.Section;

public interface SectionAccessUseCase {

    Section requireAssigned(Long teacherId, Long sectionId);
}
