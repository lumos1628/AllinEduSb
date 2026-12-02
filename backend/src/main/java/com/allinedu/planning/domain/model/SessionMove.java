package com.allinedu.planning.domain.model;

import java.time.LocalDate;

public record SessionMove(Long sessionId, Long toSlotId, LocalDate toDate) {
}
