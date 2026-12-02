package com.allinedu.scheduling.infrastructure.adapter.out.planning;

import com.allinedu.planning.domain.port.in.ClassSessionUseCase;
import com.allinedu.scheduling.domain.model.SessionMove;
import com.allinedu.scheduling.domain.port.out.ClassSessionPort;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
class PlanningClassSessionAdapter implements ClassSessionPort {

    private final ClassSessionUseCase sessions;

    PlanningClassSessionAdapter(ClassSessionUseCase sessions) {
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
        sessions.moveSessions(moves.stream()
                .map(move -> new com.allinedu.planning.domain.model.SessionMove(move.sessionId(),
                        move.toSlotId(), move.toDate()))
                .toList());
    }
}
