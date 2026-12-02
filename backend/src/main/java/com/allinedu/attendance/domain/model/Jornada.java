package com.allinedu.attendance.domain.model;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public record Jornada(
        Long id,
        Long sectionId,
        LocalDate date,
        EstadoJornada estado,
        List<Attendance> registros) {

    public Jornada {
        Objects.requireNonNull(sectionId, "sectionId");
        Objects.requireNonNull(date, "date");
        Objects.requireNonNull(estado, "estado");
        registros = List.copyOf(registros);
    }
}
