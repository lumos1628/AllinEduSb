package com.allinedu.scheduling.domain.port.out;

import com.allinedu.scheduling.domain.model.ClassOccurrence;
import com.allinedu.scheduling.domain.model.ClassOutcome;
import com.allinedu.scheduling.domain.model.ScheduleBlock;
import com.allinedu.scheduling.domain.model.Slot;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ScheduleReadPort {

    List<ScheduleBlock> findSchedule(Long sectionId, Long teacherId, LocalDate date);

    List<ClassOccurrence> findTeacherClasses(Long sectionId, Long teacherId, LocalDate from, LocalDate to);

    Optional<Slot> findSlot(Long slotId, Long sectionId, Long teacherId);

    Optional<Long> findSessionAt(Long slotId, LocalDate date);

    Optional<ClassOutcome> findOutcome(Long slotId, LocalDate date);
}
