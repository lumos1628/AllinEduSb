package com.allinedu.scheduling.domain.model;

import java.time.LocalDate;
import java.time.LocalTime;

public record ScheduleBlock(Long slotId, int dayOfWeek, LocalTime start, LocalTime end, String area,
                            boolean taughtByTeacher, ScheduledSession session, ClassOutcome outcome,
                            ScheduledSession postponed, LocalDate postponedFrom) {

    public ScheduleBlock(Long slotId, int dayOfWeek, LocalTime start, LocalTime end, String area,
                         boolean taughtByTeacher, ScheduledSession session) {
        this(slotId, dayOfWeek, start, end, area, taughtByTeacher, session, null, null, null);
    }

    public record ScheduledSession(Long id, Long unitId, Integer number, Integer total, String title, String status,
                                   int activities) {

        public ScheduledSession withTotal(Integer newTotal) {
            return new ScheduledSession(id, unitId, number, newTotal, title, status, activities);
        }
    }
}
