package com.allinedu.scheduling.infrastructure.config;

import com.allinedu.scheduling.application.RescheduleService;
import com.allinedu.scheduling.domain.model.RescheduleCommand;
import com.allinedu.scheduling.domain.model.RescheduleProposal;
import com.allinedu.scheduling.domain.port.in.RescheduleUseCase;
import java.time.Instant;
import org.springframework.transaction.annotation.Transactional;

/**
 * La transacción cruza módulos: mueve sesiones en planning y guarda el reacomodo en scheduling.
 * Esto funciona porque es un monolito; entre microservicios haría falta una saga.
 */
@Transactional
class TransactionalRescheduleUseCase implements RescheduleUseCase {

    private final RescheduleService delegate;

    TransactionalRescheduleUseCase(RescheduleService delegate) {
        this.delegate = delegate;
    }

    @Override
    @Transactional(readOnly = true)
    public RescheduleProposal propose(Long teacherId, Long sectionId, RescheduleCommand command) {
        return delegate.propose(teacherId, sectionId, command);
    }

    @Override
    public RescheduleProposal decide(Long teacherId, Long sectionId, RescheduleCommand command, boolean apply,
                                     Instant shownAt) {
        return delegate.decide(teacherId, sectionId, command, apply, shownAt);
    }
}
