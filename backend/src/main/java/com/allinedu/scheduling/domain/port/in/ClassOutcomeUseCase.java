package com.allinedu.scheduling.domain.port.in;

import com.allinedu.scheduling.domain.model.ClassOutcome;
import java.time.LocalDate;

public interface ClassOutcomeUseCase {

    ClassOutcome markAchieved(Long teacherId, Long sectionId, Long slotId, LocalDate date);

    void clearAchieved(Long teacherId, Long sectionId, Long slotId, LocalDate date);
}
