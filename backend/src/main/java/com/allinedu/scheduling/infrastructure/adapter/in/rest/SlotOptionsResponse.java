package com.allinedu.scheduling.infrastructure.adapter.in.rest;

import com.allinedu.scheduling.domain.model.SlotOptions;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

public record SlotOptionsResponse(
        Long slotId,
        LocalDate date,
        String area,
        String start,
        String end,
        Long unitId,
        String unitTitle,
        Long existingSessionId,
        List<Session> candidates,
        int overdue,
        int turn) {

    private static final DateTimeFormatter HOUR = DateTimeFormatter.ofPattern("H:mm");

    public record Session(Long id, int number, String title, String purpose, boolean approved,
                          List<String> competencies, int activities, int openKnots) {
    }

    static SlotOptionsResponse from(SlotOptions options) {
        return new SlotOptionsResponse(options.slotId(), options.date(), options.area(),
                options.start().format(HOUR), options.end().format(HOUR), options.unitId(), options.unitTitle(),
                options.existingSessionId(),
                options.candidates().stream()
                        .map(candidate -> new Session(candidate.id(), candidate.number(), candidate.title(),
                                candidate.purpose(), candidate.approved(), candidate.competencies(),
                                candidate.activities(), candidate.openKnots()))
                        .toList(),
                options.overdue(), options.turn());
    }
}
