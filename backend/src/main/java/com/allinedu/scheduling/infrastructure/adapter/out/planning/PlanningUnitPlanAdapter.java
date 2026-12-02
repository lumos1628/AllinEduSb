package com.allinedu.scheduling.infrastructure.adapter.out.planning;

import com.allinedu.planning.domain.port.in.UnitCalendarUseCase;
import com.allinedu.scheduling.domain.model.CoursePlan;
import com.allinedu.scheduling.domain.model.CourseSession;
import com.allinedu.scheduling.domain.model.LearningUnit;
import com.allinedu.scheduling.domain.model.UnscheduledSession;
import com.allinedu.scheduling.domain.port.out.UnitPlanPort;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
class PlanningUnitPlanAdapter implements UnitPlanPort {

    private final UnitCalendarUseCase calendar;

    PlanningUnitPlanAdapter(UnitCalendarUseCase calendar) {
        this.calendar = calendar;
    }

    @Override
    public Optional<LearningUnit> currentOrNextUnit(Long sectionId, LocalDate date) {
        return calendar.currentOrNextUnit(sectionId, date).map(PlanningUnitPlanAdapter::toDomain);
    }

    @Override
    public Optional<Long> unitCovering(Long sectionId, LocalDate date) {
        return calendar.unitCovering(sectionId, date);
    }

    @Override
    public Optional<LearningUnit> unit(Long unitId) {
        return calendar.unit(unitId).map(PlanningUnitPlanAdapter::toDomain);
    }

    @Override
    public List<UnscheduledSession> unscheduledSessions(Long unitId, Long areaId) {
        return calendar.unscheduledSessions(unitId, areaId).stream()
                .map(session -> new UnscheduledSession(session.id(), session.number(), session.title(),
                        session.purpose(), session.status(), session.competencies(), session.activities(),
                        session.openKnots()))
                .toList();
    }

    @Override
    public CoursePlan coursePlan(Long unitId, Long areaId, int plannedClasses) {
        var plan = calendar.coursePlan(unitId, areaId, plannedClasses);
        return new CoursePlan(plan.total(), plan.defined(), plan.pending().stream()
                .map(session -> new CourseSession(session.id(), session.number(), session.total(), session.title()))
                .toList());
    }

    private static LearningUnit toDomain(com.allinedu.planning.domain.model.LearningUnit unit) {
        return new LearningUnit(unit.id(), unit.number(), unit.title(), unit.situation(), unit.startDate(),
                unit.endDate(), unit.approvedSessions(), unit.totalSessions());
    }
}
