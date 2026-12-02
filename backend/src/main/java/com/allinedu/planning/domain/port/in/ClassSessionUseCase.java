package com.allinedu.planning.domain.port.in;

import com.allinedu.planning.domain.model.SessionMove;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Escritura de sesiones para uso interno de otros módulos.
 * No valida docente: scheduling ya validó la sección antes de llamar.
 */
public interface ClassSessionUseCase {

    Long createForClass(Long unitId, Long areaId, Long slotId, int minutes, LocalDate date, String title,
                        Long teacherId, Instant editedAt);

    void assignToClass(Long unitId, Long areaId, Long sessionId, Long slotId, LocalDate date);

    void moveSessions(List<SessionMove> moves);
}
