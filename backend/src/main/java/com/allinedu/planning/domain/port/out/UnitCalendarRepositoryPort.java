package com.allinedu.planning.domain.port.out;

import com.allinedu.planning.domain.model.CoursePlan;
import com.allinedu.planning.domain.model.LearningUnit;
import com.allinedu.planning.domain.model.UnitDetail;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface UnitCalendarRepositoryPort {

    Optional<LearningUnit> currentOrNextUnit(Long sectionId, LocalDate date);

    Optional<Long> unitCovering(Long sectionId, LocalDate date);

    Optional<LearningUnit> unit(Long unitId);

    List<UnitDetail.SessionSummary> unscheduledSessions(Long unitId, Long areaId);

    CoursePlan coursePlan(Long unitId, Long areaId, int plannedClasses);
}
