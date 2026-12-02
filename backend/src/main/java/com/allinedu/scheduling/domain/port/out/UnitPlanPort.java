package com.allinedu.scheduling.domain.port.out;

import com.allinedu.scheduling.domain.model.CoursePlan;
import com.allinedu.scheduling.domain.model.LearningUnit;
import com.allinedu.scheduling.domain.model.UnscheduledSession;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface UnitPlanPort {

    Optional<LearningUnit> currentOrNextUnit(Long sectionId, LocalDate date);

    Optional<Long> unitCovering(Long sectionId, LocalDate date);

    Optional<LearningUnit> unit(Long unitId);

    List<UnscheduledSession> unscheduledSessions(Long unitId, Long areaId);

    CoursePlan coursePlan(Long unitId, Long areaId, int plannedClasses);
}
