package com.allinedu.scheduling.infrastructure.adapter.in.rest;

import com.allinedu.scheduling.domain.model.ClassOccurrence;
import com.allinedu.scheduling.domain.model.Reschedule;
import com.allinedu.scheduling.domain.model.RescheduleProposal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

public record RescheduleProposalResponse(
        Long unitId,
        String unitTitle,
        LocalDate unitEnd,
        List<Item> items,
        int overflow) {

    private static final DateTimeFormatter HOUR = DateTimeFormatter.ofPattern("H:mm");

    public record Item(Long sessionId, String title, String area, boolean approved,
                       ClassRef from, ClassRef to, String outcome) {
    }

    public record ClassRef(Long slotId, LocalDate date, String start) {

        static ClassRef of(ClassOccurrence occurrence) {
            return occurrence == null ? null : new ClassRef(occurrence.slotId(), occurrence.date(),
                    occurrence.start().format(HOUR));
        }
    }

    static RescheduleProposalResponse from(RescheduleProposal proposal) {
        var items = proposal.plan().moves().stream()
                .map(move -> new Item(move.from().session().id(), move.from().session().title(),
                        move.from().area(), move.from().session().approved(), ClassRef.of(move.from()),
                        ClassRef.of(move.to()), move.outcome().name()))
                .toList();
        return new RescheduleProposalResponse(proposal.unitId(), proposal.unitTitle(), proposal.unitEnd(),
                items, proposal.plan().overflow().size());
    }
}
