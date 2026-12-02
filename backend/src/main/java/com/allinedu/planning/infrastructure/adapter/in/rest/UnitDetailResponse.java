package com.allinedu.planning.infrastructure.adapter.in.rest;

import com.allinedu.planning.domain.model.UnitDetail;
import java.time.LocalDate;
import java.util.List;

public record UnitDetailResponse(
        Long id,
        String title,
        String situation,
        String purpose,
        LocalDate startDate,
        LocalDate endDate,
        List<Competency> competencies,
        List<Session> sessions) {

    public record Competency(Long id, String name, String purpose, int sessions) {
    }

    public record Session(Long id, int number, String title, String purpose, boolean approved,
                          List<String> competencies, int activities, int openKnots) {
    }

    static UnitDetailResponse from(UnitDetail unit) {
        var sessions = unit.sessions().stream()
                .map(s -> new Session(s.id(), s.number(), s.title(), s.purpose(), s.approved(),
                        s.competencies(), s.activities(), s.openKnots()))
                .toList();
        var competencies = unit.competencies().stream()
                .map(c -> new Competency(c.id(), c.name(), c.purpose(), unit.sessionsWorking(c)))
                .toList();
        return new UnitDetailResponse(unit.id(), unit.title(), unit.situation(), unit.purpose(),
                unit.startDate(), unit.endDate(), competencies, sessions);
    }
}
