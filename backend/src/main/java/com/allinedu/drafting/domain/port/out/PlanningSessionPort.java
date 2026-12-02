package com.allinedu.drafting.domain.port.out;

import com.allinedu.drafting.domain.model.Knot;
import java.util.List;

/**
 * Acceso de drafting a planning: la sesión (con control de acceso por docente) y
 * el permiso sobre la unidad. La regla de acceso no se duplica: planning la aplica.
 */
public interface PlanningSessionPort {

    SessionSnapshot session(Long teacherId, Long sessionId);

    void requireUnitAccess(Long teacherId, Long unitId);

    /** Lo que el telar necesita saber de la sesión; el contenido completo sigue siendo de planning. */
    record SessionSnapshot(Long id, Long unitId, boolean teacherWrote, List<Activity> activities,
                           List<Knot> knots) {

        public SessionSnapshot {
            activities = activities == null ? List.of() : List.copyOf(activities);
            knots = knots == null ? List.of() : List.copyOf(knots);
        }
    }

    record Activity(String moment, String title, String instructions, Integer minutes) {
    }
}
