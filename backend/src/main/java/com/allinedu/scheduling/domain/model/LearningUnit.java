package com.allinedu.scheduling.domain.model;

import java.time.LocalDate;

public record LearningUnit(
        Long id,
        int number,
        String title,
        String situation,
        LocalDate startDate,
        LocalDate endDate,
        int approvedSessions,
        int totalSessions) {
}
