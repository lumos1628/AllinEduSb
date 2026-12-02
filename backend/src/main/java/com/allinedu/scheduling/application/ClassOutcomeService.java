package com.allinedu.scheduling.application;

import com.allinedu.scheduling.domain.model.ClassOutcome;
import com.allinedu.scheduling.domain.model.Slot;
import com.allinedu.scheduling.domain.port.in.ClassOutcomeUseCase;
import com.allinedu.scheduling.domain.port.out.ClassOutcomePort;
import com.allinedu.scheduling.domain.port.out.ScheduleReadPort;
import com.allinedu.scheduling.domain.port.out.SectionAccessPort;
import com.allinedu.shared.domain.exception.BusinessRuleException;
import java.time.Clock;
import java.time.LocalDate;

public class ClassOutcomeService implements ClassOutcomeUseCase {

    private final SlotAccess access;
    private final ScheduleReadPort schedule;
    private final ClassOutcomePort outcomes;
    private final Clock clock;

    public ClassOutcomeService(SectionAccessPort sections, ScheduleReadPort schedule, ClassOutcomePort outcomes,
                               Clock clock) {
        this.access = new SlotAccess(sections, schedule);
        this.schedule = schedule;
        this.outcomes = outcomes;
        this.clock = clock;
    }

    @Override
    public ClassOutcome markAchieved(Long teacherId, Long sectionId, Long slotId, LocalDate date) {
        Slot slot = access.requireOwnOn(teacherId, sectionId, slotId, date);
        if (date.isAfter(LocalDate.now(clock))) {
            throw new BusinessRuleException("Solo se puede validar una clase que ya se dictó o se está dictando.");
        }
        if (outcomes.find(slotId, date).filter(outcome -> outcome == ClassOutcome.APLAZADA).isPresent()) {
            throw new BusinessRuleException("Esa clase ya se aplazó: su sesión pasó a otra clase.");
        }
        Long sessionId = schedule.findSessionAt(slotId, date)
                .orElseThrow(() -> new BusinessRuleException(
                        "Esta clase no tiene sesión: no hay nada que validar."));
        outcomes.markAchieved(sectionId, slot, date, sessionId, teacherId);
        return ClassOutcome.LOGRADA;
    }

    @Override
    public void clearAchieved(Long teacherId, Long sectionId, Long slotId, LocalDate date) {
        access.requireOwnOn(teacherId, sectionId, slotId, date);
        if (outcomes.find(slotId, date).filter(outcome -> outcome == ClassOutcome.APLAZADA).isPresent()) {
            throw new BusinessRuleException("Una clase aplazada no se puede deshacer desde aquí.");
        }
        outcomes.clearAchieved(slotId, date);
    }
}
