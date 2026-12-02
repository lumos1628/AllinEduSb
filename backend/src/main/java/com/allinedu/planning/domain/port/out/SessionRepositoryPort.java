package com.allinedu.planning.domain.port.out;

import com.allinedu.planning.domain.model.SessionDetail;
import com.allinedu.planning.domain.model.SessionEdit;
import java.time.Instant;
import java.util.Optional;

public interface SessionRepositoryPort {

    Optional<SessionDetail> findSession(Long sessionId);

    Optional<Long> findSessionUnitId(Long sessionId);

    void updateSession(Long sessionId, Long unitId, SessionEdit edit, Long teacherId, Instant editedAt);

    void approveSession(Long sessionId, Long teacherId, Instant approvedAt);
}
