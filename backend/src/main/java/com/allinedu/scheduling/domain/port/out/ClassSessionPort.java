package com.allinedu.scheduling.domain.port.out;

import com.allinedu.scheduling.domain.model.SessionMove;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public interface ClassSessionPort {

    Long createForClass(Long unitId, Long areaId, Long slotId, int minutes, LocalDate date, String title,
                        Long teacherId, Instant editedAt);

    void assignToClass(Long unitId, Long areaId, Long sessionId, Long slotId, LocalDate date);

    void moveSessions(List<SessionMove> moves);
}
