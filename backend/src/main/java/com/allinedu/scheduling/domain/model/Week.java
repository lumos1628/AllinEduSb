package com.allinedu.scheduling.domain.model;

import java.time.LocalDate;
import java.util.List;

public record Week(
        Long sectionId,
        LocalDate weekStart,
        LocalDate today,
        List<Block> blocks,
        LearningUnit unit) {

    public record Block(ScheduleBlock schedule, CourseSession suggestion) {
    }
}
