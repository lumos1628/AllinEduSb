package com.allinedu.scheduling.infrastructure.adapter.in.rest;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record PrepareSlotRequest(@NotNull LocalDate date, Long sessionId) {
}
