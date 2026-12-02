package com.allinedu.attendance.domain.port.out;

import com.allinedu.attendance.domain.model.Jornada;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

public interface AttendanceRepositoryPort {

    Optional<Jornada> findBySectionAndDate(Long sectionId, LocalDate date);

    Jornada save(Jornada jornada, Long registeredBy, Instant confirmedAt);
}
