package com.allinedu.attendance.domain.model;

import java.time.LocalDate;
import java.util.Objects;

public record Attendance(
        Long studentId,
        String studentName,
        LocalDate date,
        EstadoAsistencia status) {

    public Attendance {
        Objects.requireNonNull(studentId, "studentId");
        Objects.requireNonNull(studentName, "studentName");
        Objects.requireNonNull(date, "date");
        Objects.requireNonNull(status, "status");
    }

    public boolean present() {
        return status == EstadoAsistencia.PRESENTE || status == EstadoAsistencia.TARDANZA;
    }
}
