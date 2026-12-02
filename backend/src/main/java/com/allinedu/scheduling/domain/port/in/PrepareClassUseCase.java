package com.allinedu.scheduling.domain.port.in;

import java.time.LocalDate;

public interface PrepareClassUseCase {

    Long prepare(Long teacherId, Long sectionId, Long slotId, LocalDate date, Long sessionId);
}
