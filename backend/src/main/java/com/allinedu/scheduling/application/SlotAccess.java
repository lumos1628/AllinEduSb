package com.allinedu.scheduling.application;

import com.allinedu.scheduling.domain.model.Slot;
import com.allinedu.scheduling.domain.port.out.ScheduleReadPort;
import com.allinedu.scheduling.domain.port.out.SectionAccessPort;
import com.allinedu.shared.domain.exception.BusinessRuleException;
import com.allinedu.shared.domain.exception.NotFoundException;
import java.time.LocalDate;

public class SlotAccess {

    private final SectionAccessPort sections;
    private final ScheduleReadPort schedule;

    public SlotAccess(SectionAccessPort sections, ScheduleReadPort schedule) {
        this.sections = sections;
        this.schedule = schedule;
    }

    public Slot requireOwnOn(Long teacherId, Long sectionId, Long slotId, LocalDate date) {
        sections.requireAssigned(teacherId, sectionId);
        Slot slot = schedule.findSlot(slotId, sectionId, teacherId)
                .orElseThrow(() -> new NotFoundException("Bloque del horario no encontrado"));
        if (!slot.taughtByTeacher()) {
            throw new BusinessRuleException("Esta clase la dicta otro docente.");
        }
        if (!slot.fallsOn(date)) {
            throw new BusinessRuleException("Ese bloque no se dicta en la fecha indicada.");
        }
        return slot;
    }
}
