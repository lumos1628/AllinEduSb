package com.allinedu.planning.domain.port.in;

import com.allinedu.planning.domain.model.CoursePlan;
import com.allinedu.planning.domain.model.LearningUnit;
import com.allinedu.planning.domain.model.UnitDetail;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Lectura del calendario de unidades para uso interno de otros módulos.
 * No valida docente: scheduling ya validó la sección antes de llamar.
 */
public interface UnitCalendarUseCase {

    Optional<LearningUnit> currentOrNextUnit(Long sectionId, LocalDate date);

    Optional<Long> unitCovering(Long sectionId, LocalDate date);

    Optional<LearningUnit> unit(Long unitId);

    List<UnitDetail.SessionSummary> unscheduledSessions(Long unitId, Long areaId);

    CoursePlan coursePlan(Long unitId, Long areaId, int plannedClasses);
}
