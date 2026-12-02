package com.allinedu.scheduling.infrastructure.adapter.in.rest;

import com.allinedu.scheduling.domain.model.CourseSession;
import com.allinedu.scheduling.domain.model.LearningUnit;
import com.allinedu.scheduling.domain.model.ScheduleBlock;
import com.allinedu.scheduling.domain.model.Week;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

public record WeekResponse(
        Long sectionId,
        LocalDate weekStart,
        LocalDate today,
        List<Block> blocks,
        Unit unit) {

    private static final DateTimeFormatter HOUR = DateTimeFormatter.ofPattern("H:mm");

    public record Block(Long slotId, int dayOfWeek, LocalDate date, String start, String end, String area,
                        boolean mine, Session session, Suggestion suggestion, String outcome, Session postponed,
                        LocalDate postponedFrom) {

        static Block from(Week.Block block, LocalDate weekStart) {
            ScheduleBlock b = block.schedule();
            CourseSession next = block.suggestion();
            return new Block(b.slotId(), b.dayOfWeek(), weekStart.plusDays(b.dayOfWeek() - 1L),
                    b.start().format(HOUR), b.end().format(HOUR), b.area(), b.taughtByTeacher(),
                    Session.of(b.session()),
                    next == null ? null : new Suggestion(next.id(), next.number(), next.total(), next.title()),
                    b.outcome() == null ? null : b.outcome().name(),
                    Session.of(b.postponed()), b.postponedFrom());
        }
    }

    public record Suggestion(Long sessionId, int number, int total, String title) {
    }

    public record Session(Long id, Long unitId, Integer number, Integer total, String title, boolean approved,
                          int activities) {

        static Session of(ScheduleBlock.ScheduledSession session) {
            return session == null ? null : new Session(session.id(), session.unitId(), session.number(),
                    session.total(), session.title(), "PUBLICADA".equals(session.status()), session.activities());
        }
    }

    public record Unit(Long id, int number, String title, String situation, LocalDate startDate, LocalDate endDate,
                       int approvedSessions, int totalSessions) {

        static Unit from(LearningUnit unit) {
            return new Unit(unit.id(), unit.number(), unit.title(), unit.situation(), unit.startDate(),
                    unit.endDate(), unit.approvedSessions(), unit.totalSessions());
        }
    }

    static WeekResponse from(Week week) {
        return new WeekResponse(week.sectionId(), week.weekStart(), week.today(),
                week.blocks().stream().map(block -> Block.from(block, week.weekStart())).toList(),
                week.unit() == null ? null : Unit.from(week.unit()));
    }
}
