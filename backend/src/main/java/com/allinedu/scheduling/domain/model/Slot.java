package com.allinedu.scheduling.domain.model;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;

public record Slot(Long id, Long sectionId, int dayOfWeek, LocalTime start, LocalTime end,
                   Long areaId, String area, boolean taughtByTeacher) {

    public boolean fallsOn(LocalDate date) {
        return date.getDayOfWeek() == DayOfWeek.of(dayOfWeek);
    }

    public int minutes() {
        return (int) Duration.between(start, end).toMinutes();
    }
}
