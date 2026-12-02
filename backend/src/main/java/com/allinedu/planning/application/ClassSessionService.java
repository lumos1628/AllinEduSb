package com.allinedu.planning.application;

import com.allinedu.planning.domain.model.SessionMove;
import com.allinedu.planning.domain.port.in.ClassSessionUseCase;
import com.allinedu.planning.domain.port.out.ClassSessionRepositoryPort;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public class ClassSessionService implements ClassSessionUseCase {

    private final ClassSessionRepositoryPort sessions;

    public ClassSessionService(ClassSessionRepositoryPort sessions) {
        this.sessions = sessions;
    }

    @Override
    public Long createForClass(Long unitId, Long areaId, Long slotId, int minutes, LocalDate date, String title,
                               Long teacherId, Instant editedAt) {
        return sessions.createForClass(unitId, areaId, slotId, minutes, date, title, teacherId, editedAt);
    }

    @Override
    public void assignToClass(Long unitId, Long areaId, Long sessionId, Long slotId, LocalDate date) {
        sessions.assignToClass(unitId, areaId, sessionId, slotId, date);
    }

    @Override
    public void moveSessions(List<SessionMove> moves) {
        sessions.moveSessions(moves);
    }
}
