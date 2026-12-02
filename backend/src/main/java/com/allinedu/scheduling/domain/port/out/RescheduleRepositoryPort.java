package com.allinedu.scheduling.domain.port.out;

import com.allinedu.scheduling.domain.model.ClassOccurrence;
import com.allinedu.scheduling.domain.model.RescheduleDecision;
import java.time.LocalDate;
import java.util.List;

public interface RescheduleRepositoryPort {

    List<ClassOccurrence> findTeacherClasses(Long sectionId, Long teacherId, LocalDate from, LocalDate to);

    void save(RescheduleDecision decision);
}
