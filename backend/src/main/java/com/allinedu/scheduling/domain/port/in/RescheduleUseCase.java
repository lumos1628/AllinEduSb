package com.allinedu.scheduling.domain.port.in;

import com.allinedu.scheduling.domain.model.RescheduleCommand;
import com.allinedu.scheduling.domain.model.RescheduleProposal;
import java.time.Instant;

public interface RescheduleUseCase {

    RescheduleProposal propose(Long teacherId, Long sectionId, RescheduleCommand command);

    RescheduleProposal decide(Long teacherId, Long sectionId, RescheduleCommand command, boolean apply,
                              Instant shownAt);
}
