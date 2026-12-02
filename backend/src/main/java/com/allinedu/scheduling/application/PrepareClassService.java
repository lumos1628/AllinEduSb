package com.allinedu.scheduling.application;

import com.allinedu.scheduling.domain.model.ClassOutcome;
import com.allinedu.scheduling.domain.model.Slot;
import com.allinedu.scheduling.domain.port.in.PrepareClassUseCase;
import com.allinedu.scheduling.domain.port.out.ClassOutcomePort;
import com.allinedu.scheduling.domain.port.out.ClassSessionPort;
import com.allinedu.scheduling.domain.port.out.ScheduleReadPort;
import com.allinedu.scheduling.domain.port.out.SectionAccessPort;
import com.allinedu.scheduling.domain.port.out.UnitPlanPort;
import com.allinedu.shared.domain.exception.BusinessRuleException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

public class PrepareClassService implements PrepareClassUseCase {

    private static final Locale ES = Locale.forLanguageTag("es-PE");

    private final SlotAccess access;
    private final ScheduleReadPort schedule;
    private final UnitPlanPort units;
    private final ClassSessionPort sessions;
    private final ClassOutcomePort outcomes;
    private final Clock clock;

    public PrepareClassService(SectionAccessPort sections, ScheduleReadPort schedule, UnitPlanPort units,
                               ClassSessionPort sessions, ClassOutcomePort outcomes, Clock clock) {
        this.access = new SlotAccess(sections, schedule);
        this.schedule = schedule;
        this.units = units;
        this.sessions = sessions;
        this.outcomes = outcomes;
        this.clock = clock;
    }

    @Override
    public Long prepare(Long teacherId, Long sectionId, Long slotId, LocalDate date, Long sessionId) {
        Slot slot = access.requireOwnOn(teacherId, sectionId, slotId, date);

        var existing = schedule.findSessionAt(slotId, date);
        if (existing.isPresent()) {
            return existing.get();
        }
        if (outcomes.find(slotId, date).filter(o -> o == ClassOutcome.APLAZADA).isPresent()) {
            throw new BusinessRuleException("Esa clase ya se aplazó: su sesión pasó a otra clase.");
        }
        Long unitId = units.unitCovering(sectionId, date)
                .orElseThrow(() -> new BusinessRuleException(
                        "No hay una unidad que cubra esa fecha. Crea o extiende la unidad primero."));

        if (sessionId != null) {
            List<Long> candidates = units.unscheduledSessions(unitId, slot.areaId()).stream()
                    .map(candidate -> candidate.id())
                    .toList();
            if (!candidates.contains(sessionId)) {
                throw new BusinessRuleException("Esa sesión ya tiene fecha o no es de esta área y unidad.");
            }
            sessions.assignToClass(unitId, slot.areaId(), sessionId, slotId, date);
            return sessionId;
        }

        String day = date.getDayOfWeek().getDisplayName(TextStyle.FULL, ES);
        String title = slot.area() + " del " + day + " " + date.getDayOfMonth();
        return sessions.createForClass(unitId, slot.areaId(), slotId, slot.minutes(), date, title, teacherId,
                clock.instant());
    }
}
