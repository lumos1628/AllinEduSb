package com.allinedu.planning.domain.model;

import java.time.LocalDate;
import java.util.List;

public record UnitDetail(
        Long id,
        String title,
        String situation,
        String purpose,
        LocalDate startDate,
        LocalDate endDate,
        List<Competency> competencies,
        List<SessionSummary> sessions) {

    public int sessionsWorking(Competency competency) {
        return (int) sessions.stream()
                .filter(session -> session.competencies().contains(competency.name()))
                .count();
    }

    public record Competency(Long id, String name, String purpose) {
    }

    public record SessionSummary(Long id, int number, String title, String purpose, String status,
                                 List<String> competencies, int activities, int openKnots) {

        public boolean approved() {
            return "PUBLICADA".equals(status);
        }
    }
}
