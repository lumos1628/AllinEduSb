package com.allinedu.planning.domain.port.in;

import com.allinedu.planning.domain.model.SessionDetail;
import com.allinedu.planning.domain.model.SessionEdit;

public interface SessionUseCase {

    SessionDetail getSession(Long teacherId, Long sessionId);

    SessionDetail updateSession(Long teacherId, Long sessionId, SessionEdit edit);

    SessionDetail approveSession(Long teacherId, Long sessionId);
}
