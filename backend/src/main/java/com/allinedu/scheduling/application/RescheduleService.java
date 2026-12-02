package com.allinedu.scheduling.application;

import com.allinedu.scheduling.domain.model.ClassOccurrence;
import com.allinedu.scheduling.domain.model.MotivoReacomodo;
import com.allinedu.scheduling.domain.model.Reschedule;
import com.allinedu.scheduling.domain.model.RescheduleCommand;
import com.allinedu.scheduling.domain.model.RescheduleDecision;
import com.allinedu.scheduling.domain.model.RescheduleProposal;
import com.allinedu.scheduling.domain.model.SessionMove;
import com.allinedu.scheduling.domain.model.Slot;
import com.allinedu.scheduling.domain.port.in.RescheduleUseCase;
import com.allinedu.scheduling.domain.port.out.ClassSessionPort;
import com.allinedu.scheduling.domain.port.out.RescheduleRepositoryPort;
import com.allinedu.scheduling.domain.port.out.SectionAccessPort;
import com.allinedu.scheduling.domain.port.out.UnitPlanPort;
import com.allinedu.shared.domain.exception.BusinessRuleException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

public class RescheduleService implements RescheduleUseCase {

    private record Computed(com.allinedu.scheduling.domain.model.LearningUnit unit, Reschedule.Plan plan,
                            Predicate<ClassOccurrence> blocked) {

        List<Reschedule.Move> postponed() {
            return plan.moves().stream().filter(move -> blocked.test(move.from())).toList();
        }
    }

    private final SlotAccess access;
    private final UnitPlanPort units;
    private final RescheduleRepositoryPort reschedules;
    private final ClassSessionPort sessions;
    private final Clock clock;

    public RescheduleService(SectionAccessPort sections, com.allinedu.scheduling.domain.port.out.ScheduleReadPort schedule,
                             UnitPlanPort units, RescheduleRepositoryPort reschedules, ClassSessionPort sessions,
                             Clock clock) {
        this.access = new SlotAccess(sections, schedule);
        this.units = units;
        this.reschedules = reschedules;
        this.sessions = sessions;
        this.clock = clock;
    }

    @Override
    public RescheduleProposal propose(Long teacherId, Long sectionId, RescheduleCommand command) {
        Computed computed = compute(teacherId, sectionId, command);
        return proposal(computed);
    }

    @Override
    public RescheduleProposal decide(Long teacherId, Long sectionId, RescheduleCommand command, boolean apply,
                                     Instant shownAt) {
        Computed computed = compute(teacherId, sectionId, command);
        if (apply) {
            int overflow = computed.plan().overflow().size();
            if (overflow > 0) {
                throw new BusinessRuleException(overflow == 1
                        ? "Una sesión no cabe antes del fin de la unidad. Elige cuál queda sin fecha."
                        : overflow + " sesiones no caben antes del fin de la unidad. Elige cuáles quedan sin fecha.");
            }
            if (computed.plan().moves().isEmpty()) {
                throw new BusinessRuleException("No hay sesiones que correr.");
            }
        }
        Instant now = clock.instant();
        Instant seen = shownAt == null || shownAt.isAfter(now) ? null : shownAt;
        RescheduleDecision decision = new RescheduleDecision(sectionId, computed.unit().id(), command.slotId(),
                command.date(), command.reason(), wholeDay(command), command.activity(), apply,
                command.leaveOutOrEmpty().isEmpty(), seen, teacherId, computed.plan().moves(),
                computed.postponed());
        if (apply) {
            sessions.moveSessions(computed.plan().moves().stream()
                    .map(move -> new SessionMove(move.from().session().id(),
                            move.to() == null ? null : move.to().slotId(),
                            move.to() == null ? null : move.to().date()))
                    .toList());
        }
        reschedules.save(decision);
        return proposal(computed);
    }

    private Computed compute(Long teacherId, Long sectionId, RescheduleCommand command) {
        Slot slot = access.requireOwnOn(teacherId, sectionId, command.slotId(), command.date());
        if (command.reason() == MotivoReacomodo.NO_SE_LOGRO
                && command.date().isAfter(LocalDate.now(clock))) {
            throw new BusinessRuleException("Solo se puede marcar como no lograda una clase que ya se dictó.");
        }

        Long unitId = units.unitCovering(sectionId, command.date())
                .orElseThrow(() -> new BusinessRuleException(
                        "Ninguna unidad cubre esa fecha: no hay nada que reacomodar."));
        var unit = units.unit(unitId).orElseThrow();

        var classes = reschedules.findTeacherClasses(sectionId, teacherId, command.date(), unit.endDate());
        Predicate<ClassOccurrence> blocked = wholeDay(command)
                ? occurrence -> occurrence.date().equals(command.date())
                : occurrence -> occurrence.isAt(command.slotId(), command.date());

        if (command.reason() == MotivoReacomodo.NO_SE_LOGRO
                && classes.stream().noneMatch(occurrence -> blocked.test(occurrence)
                        && occurrence.bookedIn(unitId))) {
            throw new BusinessRuleException("Esa clase no tiene una sesión de la unidad.");
        }
        Set<Long> leaveOut = new HashSet<>(command.leaveOutOrEmpty());
        var plan = Reschedule.propose(classes, blocked, unitId, leaveOut);
        return new Computed(unit, plan, blocked);
    }

    private static RescheduleProposal proposal(Computed computed) {
        return new RescheduleProposal(computed.unit().id(), computed.unit().title(),
                computed.unit().endDate(), computed.plan());
    }

    private static boolean wholeDay(RescheduleCommand command) {
        return command.reason() == MotivoReacomodo.ACTIVIDAD && command.wholeDay();
    }
}
