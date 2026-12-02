package com.allinedu.scheduling.domain.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record SlotOptions(
        Long slotId,
        LocalDate date,
        String area,
        LocalTime start,
        LocalTime end,
        Long unitId,
        String unitTitle,
        Long existingSessionId,
        List<UnscheduledSession> candidates,
        int overdue,
        int turn) {
}
