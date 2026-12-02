package com.allinedu.scheduling.application;

import com.allinedu.scheduling.domain.model.Slot;
import com.allinedu.scheduling.domain.model.SlotOptions;
import com.allinedu.scheduling.domain.port.in.SlotUseCase;
import com.allinedu.scheduling.domain.port.out.ScheduleReadPort;
import com.allinedu.scheduling.domain.port.out.SectionAccessPort;
import com.allinedu.scheduling.domain.port.out.UnitPlanPort;
import com.allinedu.shared.domain.exception.BusinessRuleException;
import com.allinedu.shared.domain.exception.NotFoundException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

public class SlotService implements SlotUseCase {

    private final SlotAccess access;
    private final ScheduleReadPort schedule;
    private final UnitPlanPort units;
    private final Clock clock;

    public SlotService(SectionAccessPort sections, ScheduleReadPort schedule, UnitPlanPort units, Clock clock) {
        this.access = new SlotAccess(sections, schedule);
        this.schedule = schedule;
        this.units = units;
        this.clock = clock;
    }

    @Override
    public SlotOptions getOptions(Long teacherId, Long sectionId, Long slotId, LocalDate date) {
        Slot slot = access.requireOwnOn(teacherId, sectionId, slotId, date);
        Long existing = schedule.findSessionAt(slotId, date).orElse(null);
        Long unitId = units.unitCovering(sectionId, date).orElse(null);

        String unitTitle = null;
        int overdue = 0;
        int turn = 0;
        var candidates = List.<com.allinedu.scheduling.domain.model.UnscheduledSession>of();
        if (unitId != null) {
            var unit = units.unit(unitId).orElse(null);
            unitTitle = unit == null ? null : unit.title();
            if (unit != null && unit.startDate() != null && unit.startDate().isBefore(date)) {
                LocalDate today = LocalDate.now(clock);
                var empty = schedule.findTeacherClasses(sectionId, teacherId, unit.startDate(), date.minusDays(1)).stream()
                        .filter(c -> c.areaId().equals(slot.areaId()) && c.session() == null && c.outcome() == null)
                        .toList();
                turn = empty.size();
                overdue = (int) empty.stream().filter(c -> c.date().isBefore(today)).count();
            }
            candidates = units.unscheduledSessions(unitId, slot.areaId());
        }
        return new SlotOptions(slot.id(), date, slot.area(), slot.start(), slot.end(), unitId, unitTitle,
                existing, candidates, Math.min(overdue, candidates.size()), turn);
    }

}
