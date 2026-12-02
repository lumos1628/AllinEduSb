package com.allinedu.scheduling.domain.model;

import java.time.LocalDate;
import java.util.List;

public record RescheduleCommand(
        Long slotId,
        LocalDate date,
        MotivoReacomodo reason,
        boolean wholeDay,
        String activity,
        List<Long> leaveOut) {

    public List<Long> leaveOutOrEmpty() {
        return leaveOut == null ? List.of() : leaveOut;
    }
}
