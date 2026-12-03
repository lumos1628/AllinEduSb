package com.allinedu.assistant.domain.port.in;

import com.allinedu.assistant.domain.model.AssistantReply;

/** La única puerta del core hacia la mascota. */
public interface AssistantUseCase {

    AssistantReply reply(Long teacherId, String teacherName, String screen, String message);

    void reset(Long teacherId);
}
