package com.allinedu.school.domain.port.out;

import com.allinedu.school.domain.model.Section;
import java.util.List;
import java.util.Optional;

public interface SectionRepositoryPort {

    List<Section> findByTeacherId(Long teacherId);

    Optional<Section> findAssignedToTeacher(Long teacherId, Long sectionId);
}
