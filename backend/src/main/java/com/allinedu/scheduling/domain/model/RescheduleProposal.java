package com.allinedu.scheduling.domain.model;

import java.time.LocalDate;

public record RescheduleProposal(
        Long unitId,
        String unitTitle,
        LocalDate unitEnd,
        Reschedule.Plan plan) {
}
