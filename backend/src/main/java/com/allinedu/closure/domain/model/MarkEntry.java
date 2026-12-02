package com.allinedu.closure.domain.model;

public record MarkEntry(
        Long enrollmentId,
        Long competencyId,
        AchievementLevel level,
        String conclusion,
        String recommendation) {
}
