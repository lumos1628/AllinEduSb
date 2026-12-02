package com.allinedu.scheduling.infrastructure.adapter.in.rest;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public record RescheduleDecisionRequest(
        @NotNull @Valid RescheduleRequest proposal,
        boolean apply,
        Instant shownAt) {
}
