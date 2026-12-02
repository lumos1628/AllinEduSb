package com.allinedu.scheduling.domain.port.in;

import com.allinedu.scheduling.domain.model.Week;
import java.time.LocalDate;

public interface WeekUseCase {

    Week getWeek(Long teacherId, Long sectionId, LocalDate date);
}
