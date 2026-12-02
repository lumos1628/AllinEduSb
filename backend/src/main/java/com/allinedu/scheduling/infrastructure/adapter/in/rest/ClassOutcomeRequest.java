package com.allinedu.scheduling.infrastructure.adapter.in.rest;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record ClassOutcomeRequest(@NotNull LocalDate date) {
}
