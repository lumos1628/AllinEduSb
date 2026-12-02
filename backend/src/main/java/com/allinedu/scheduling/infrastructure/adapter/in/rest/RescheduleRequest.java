package com.allinedu.scheduling.infrastructure.adapter.in.rest;

import com.allinedu.scheduling.domain.model.MotivoReacomodo;
import com.allinedu.scheduling.domain.model.RescheduleCommand;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

public record RescheduleRequest(
        @NotNull Long slotId,
        @NotNull LocalDate date,
        @NotNull MotivoReacomodo reason,
        boolean wholeDay,
        @Size(max = 180) String activity,
        List<Long> leaveOut) {

    public List<Long> leaveOutOrEmpty() {
        return leaveOut == null ? List.of() : leaveOut;
    }

    public RescheduleCommand toDomain() {
        return new RescheduleCommand(slotId, date, reason, wholeDay, activity, leaveOutOrEmpty());
    }
}
