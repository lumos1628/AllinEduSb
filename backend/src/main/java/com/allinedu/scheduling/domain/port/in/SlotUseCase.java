package com.allinedu.scheduling.domain.port.in;

import com.allinedu.scheduling.domain.model.SlotOptions;
import java.time.LocalDate;

public interface SlotUseCase {

    SlotOptions getOptions(Long teacherId, Long sectionId, Long slotId, LocalDate date);
}
