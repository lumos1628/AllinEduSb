package com.allinedu.closure.domain.model;

import java.time.LocalDate;
import java.util.List;

public record BimesterClosure(Period period, List<Competency> competencies, List<StudentMarks> students) {

    public record Period(Long id, String name, LocalDate startDate, LocalDate endDate) {
    }

    public record Competency(Long id, String name) {
    }

    public record StudentMarks(Long enrollmentId, String name, String code, List<Mark> marks) {
    }

    public record Mark(Long competencyId, String level, String previousLevel, String conclusion,
                       String recommendation) {

        public boolean missingConclusion() {
            if (level == null) {
                return false;
            }
            AchievementLevel achievement = AchievementLevel.valueOf(level);
            return achievement.requiresConclusionInPrimary()
                    && (isBlank(conclusion) || isBlank(recommendation));
        }

        private static boolean isBlank(String value) {
            return value == null || value.isBlank();
        }
    }

    public boolean hasCompetency(Long competencyId) {
        return competencies.stream().anyMatch(competency -> competency.id().equals(competencyId));
    }

    public boolean hasStudent(Long enrollmentId) {
        return students.stream().anyMatch(student -> student.enrollmentId().equals(enrollmentId));
    }

    public int pendingConclusions() {
        return (int) students.stream()
                .flatMap(student -> student.marks().stream())
                .filter(Mark::missingConclusion)
                .count();
    }
}
