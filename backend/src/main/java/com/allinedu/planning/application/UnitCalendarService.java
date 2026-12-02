package com.allinedu.planning.application;

import com.allinedu.planning.domain.model.CoursePlan;
import com.allinedu.planning.domain.model.LearningUnit;
import com.allinedu.planning.domain.model.UnitDetail;
import com.allinedu.planning.domain.port.in.UnitCalendarUseCase;
import com.allinedu.planning.domain.port.out.UnitCalendarRepositoryPort;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class UnitCalendarService implements UnitCalendarUseCase {

    private final UnitCalendarRepositoryPort calendar;

    public UnitCalendarService(UnitCalendarRepositoryPort calendar) {
        this.calendar = calendar;
    }

    @Override
    public Optional<LearningUnit> currentOrNextUnit(Long sectionId, LocalDate date) {
        return calendar.currentOrNextUnit(sectionId, date);
    }

    @Override
    public Optional<Long> unitCovering(Long sectionId, LocalDate date) {
        return calendar.unitCovering(sectionId, date);
    }

    @Override
    public Optional<LearningUnit> unit(Long unitId) {
        return calendar.unit(unitId);
    }

    @Override
    public List<UnitDetail.SessionSummary> unscheduledSessions(Long unitId, Long areaId) {
        return calendar.unscheduledSessions(unitId, areaId);
    }

    @Override
    public CoursePlan coursePlan(Long unitId, Long areaId, int plannedClasses) {
        return calendar.coursePlan(unitId, areaId, plannedClasses);
    }
}
