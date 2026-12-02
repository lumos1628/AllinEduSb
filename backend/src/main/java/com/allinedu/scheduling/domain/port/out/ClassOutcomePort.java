package com.allinedu.scheduling.domain.port.out;

import com.allinedu.scheduling.domain.model.ClassOutcome;
import com.allinedu.scheduling.domain.model.Slot;
import java.time.LocalDate;
import java.util.Optional;

public interface ClassOutcomePort {

    Optional<ClassOutcome> find(Long slotId, LocalDate date);

    void markAchieved(Long sectionId, Slot slot, LocalDate date, Long sessionId, Long teacherId);

    boolean clearAchieved(Long slotId, LocalDate date);
}
