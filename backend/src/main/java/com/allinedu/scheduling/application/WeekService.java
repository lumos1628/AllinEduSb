package com.allinedu.scheduling.application;

import com.allinedu.scheduling.domain.model.ClassOccurrence;
import com.allinedu.scheduling.domain.model.CourseSession;
import com.allinedu.scheduling.domain.model.LearningUnit;
import com.allinedu.scheduling.domain.model.NextSessions;
import com.allinedu.scheduling.domain.model.ScheduleBlock;
import com.allinedu.scheduling.domain.model.Week;
import com.allinedu.scheduling.domain.port.in.WeekUseCase;
import com.allinedu.scheduling.domain.port.out.ScheduleReadPort;
import com.allinedu.scheduling.domain.port.out.SectionAccessPort;
import com.allinedu.scheduling.domain.port.out.UnitPlanPort;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class WeekService implements WeekUseCase {

    private final SectionAccessPort sections;
    private final ScheduleReadPort schedule;
    private final UnitPlanPort units;
    private final Clock clock;

    public WeekService(SectionAccessPort sections, ScheduleReadPort schedule, UnitPlanPort units, Clock clock) {
        this.sections = sections;
        this.schedule = schedule;
        this.units = units;
        this.clock = clock;
    }

    @Override
    public Week getWeek(Long teacherId, Long sectionId, LocalDate date) {
        sections.requireAssigned(teacherId, sectionId);
        LocalDate today = date != null ? date : LocalDate.now(clock);
        LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));

        var currentUnit = units.currentOrNextUnit(sectionId, today);
        var unitClasses = currentUnit
                .map(unit -> schedule.findTeacherClasses(sectionId, teacherId, unit.startDate(), unit.endDate()))
                .orElse(List.of());
        var next = currentUnit.map(unit -> nextSessions(unit, unitClasses, weekStart)).orElse(Map.of());
        var classesByArea = unitClasses.stream()
                .collect(Collectors.groupingBy(ClassOccurrence::area, Collectors.summingInt(c -> 1)));

        var blocks = schedule.findSchedule(sectionId, teacherId, today).stream()
                .map(block -> currentUnit.map(unit -> withCourseTotals(block, unit.id(), classesByArea)).orElse(block))
                .map(block -> new Week.Block(block,
                        next.get(new NextSessions.ClassKey(block.slotId(),
                                weekStart.plusDays(block.dayOfWeek() - 1L)))))
                .toList();
        return new Week(sectionId, weekStart, today, blocks, currentUnit.orElse(null));
    }

    private static ScheduleBlock withCourseTotals(ScheduleBlock block, Long unitId,
                                                  Map<String, Integer> classesByArea) {
        int classes = classesByArea.getOrDefault(block.area(), 0);
        return new ScheduleBlock(block.slotId(), block.dayOfWeek(), block.start(), block.end(), block.area(),
                block.taughtByTeacher(), withTotal(block.session(), unitId, classes), block.outcome(),
                withTotal(block.postponed(), unitId, classes), block.postponedFrom());
    }

    private static ScheduleBlock.ScheduledSession withTotal(ScheduleBlock.ScheduledSession session, Long unitId,
                                                            int classes) {
        if (session == null || !unitId.equals(session.unitId())) {
            return session;
        }
        return session.withTotal(Math.max(classes, session.total() == null ? 0 : session.total()));
    }

    private Map<NextSessions.ClassKey, CourseSession> nextSessions(LearningUnit unit,
                                                                   List<ClassOccurrence> unitClasses,
                                                                   LocalDate weekStart) {
        LocalDate from = max(LocalDate.now(clock), unit.startDate());
        LocalDate to = min(unit.endDate(), weekStart.plusDays(6));
        if (from.isAfter(to)) {
            return Map.of();
        }
        var classes = unitClasses.stream().filter(c -> !c.date().isAfter(to)).toList();
        var classesByAreaId = unitClasses.stream()
                .collect(Collectors.groupingBy(ClassOccurrence::areaId, Collectors.summingInt(c -> 1)));
        return NextSessions.assign(classes, from,
                area -> units.coursePlan(unit.id(), area, classesByAreaId.getOrDefault(area, 0)));
    }

    private static LocalDate max(LocalDate a, LocalDate b) {
        return a.isAfter(b) ? a : b;
    }

    private static LocalDate min(LocalDate a, LocalDate b) {
        return a.isBefore(b) ? a : b;
    }
}
