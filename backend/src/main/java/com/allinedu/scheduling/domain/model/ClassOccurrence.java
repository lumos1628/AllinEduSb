package com.allinedu.scheduling.domain.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;

public record ClassOccurrence(Long slotId, LocalDate date, LocalTime start, Long areaId, String area,
                              Booked session, ClassOutcome outcome) implements Comparable<ClassOccurrence> {

    public ClassOccurrence(Long slotId, LocalDate date, LocalTime start, Long areaId, String area, Booked session) {
        this(slotId, date, start, areaId, area, session, null);
    }

    public record Booked(Long id, Long unitId, String title, boolean approved) {
    }

    private static final Comparator<ClassOccurrence> ORDER = Comparator
            .comparing(ClassOccurrence::date)
            .thenComparing(ClassOccurrence::start)
            .thenComparing(ClassOccurrence::slotId);

    public boolean isAt(Long otherSlotId, LocalDate otherDate) {
        return slotId.equals(otherSlotId) && date.equals(otherDate);
    }

    public boolean sameClassAs(ClassOccurrence other) {
        return isAt(other.slotId, other.date);
    }

    public boolean bookedIn(Long unitId) {
        return session != null && unitId.equals(session.unitId());
    }

    @Override
    public int compareTo(ClassOccurrence other) {
        return ORDER.compare(this, other);
    }
}
