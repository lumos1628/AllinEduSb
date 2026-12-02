package com.allinedu.planning.application;

import com.allinedu.planning.domain.model.SessionDetail;
import com.allinedu.planning.domain.model.SessionEdit;
import com.allinedu.planning.domain.port.in.SessionUseCase;
import com.allinedu.planning.domain.port.out.SessionRepositoryPort;
import com.allinedu.shared.domain.exception.NotFoundException;
import java.time.Clock;

public class SessionService implements SessionUseCase {

    private static final String SESSION_NOT_FOUND = "Sesión no encontrada";

    private final SessionRepositoryPort sessions;
    private final UnitAccessPolicy access;
    private final Clock clock;

    public SessionService(SessionRepositoryPort sessions, UnitAccessPolicy access, Clock clock) {
        this.sessions = sessions;
        this.access = access;
        this.clock = clock;
    }

    @Override
    public SessionDetail getSession(Long teacherId, Long sessionId) {
        SessionDetail session = sessions.findSession(sessionId)
                .orElseThrow(() -> new NotFoundException(SESSION_NOT_FOUND));
        if (session.unitId() == null) {
            throw new NotFoundException(SESSION_NOT_FOUND);
        }
        access.requireAccess(teacherId, session.unitId());
        return session;
    }

    @Override
    public SessionDetail updateSession(Long teacherId, Long sessionId, SessionEdit edit) {
        Long unitId = checkSessionAccess(teacherId, sessionId);
        edit.validate();
        sessions.updateSession(sessionId, unitId, edit, teacherId, clock.instant());
        return sessions.findSession(sessionId)
                .orElseThrow(() -> new NotFoundException(SESSION_NOT_FOUND));
    }

    @Override
    public SessionDetail approveSession(Long teacherId, Long sessionId) {
        checkSessionAccess(teacherId, sessionId);
        sessions.approveSession(sessionId, teacherId, clock.instant());
        return sessions.findSession(sessionId)
                .orElseThrow(() -> new NotFoundException(SESSION_NOT_FOUND));
    }

    private Long checkSessionAccess(Long teacherId, Long sessionId) {
        Long unitId = sessions.findSessionUnitId(sessionId)
                .orElseThrow(() -> new NotFoundException(SESSION_NOT_FOUND));
        access.requireAccess(teacherId, unitId);
        return unitId;
    }
}
