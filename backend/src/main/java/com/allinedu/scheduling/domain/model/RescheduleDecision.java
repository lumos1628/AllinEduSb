package com.allinedu.scheduling.domain.model;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record RescheduleDecision(Long sectionId, Long unitId, Long slotId, LocalDate date,
                                 MotivoReacomodo reason, boolean wholeDay, String activity,
                                 boolean applied, boolean unchanged, Instant shownAt, Long teacherId,
                                 List<Reschedule.Move> moves, List<Reschedule.Move> postponed) {
}
