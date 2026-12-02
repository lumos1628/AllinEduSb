package com.allinedu.drafting.infrastructure.adapter.out.planning;

import com.allinedu.drafting.domain.model.Knot;
import com.allinedu.drafting.domain.port.out.PlanningSessionPort;
import com.allinedu.planning.domain.model.SessionDetail;
import com.allinedu.planning.domain.port.in.SessionUseCase;
import com.allinedu.planning.domain.port.in.UnitAccessUseCase;
import org.springframework.stereotype.Component;

/**
 * Adaptador hacia los puertos de entrada de planning. No duplica la regla de acceso:
 * SessionUseCase y UnitAccessUseCase la aplican; aquí solo se traduce el modelo.
 */
@Component
class PlanningSessionAdapter implements PlanningSessionPort {

    private final SessionUseCase sessions;
    private final UnitAccessUseCase unitAccess;

    PlanningSessionAdapter(SessionUseCase sessions, UnitAccessUseCase unitAccess) {
        this.sessions = sessions;
        this.unitAccess = unitAccess;
    }

    @Override
    public SessionSnapshot session(Long teacherId, Long sessionId) {
        SessionDetail session = sessions.getSession(teacherId, sessionId);
        return new SessionSnapshot(session.id(), session.unitId(), session.hasTeacherWriting(),
                session.activities().stream()
                        .map(activity -> new Activity(activity.moment(), activity.title(),
                                activity.instructions(), activity.minutes()))
                        .toList(),
                session.knots().stream()
                        .map(knot -> new Knot(knot.id(), knot.type(), knot.question(), knot.fragment(),
                                knot.state(), knot.answer()))
                        .toList());
    }

    @Override
    public void requireUnitAccess(Long teacherId, Long unitId) {
        unitAccess.requireAccess(teacherId, unitId);
    }
}
