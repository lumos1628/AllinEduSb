package com.allinedu.attendance.domain.model;

import java.util.Objects;

public record AttendanceMark(
        Long studentId,
        EstadoAsistencia status) {

    public AttendanceMark {
        Objects.requireNonNull(studentId, "studentId");
        Objects.requireNonNull(status, "status");
    }
}
