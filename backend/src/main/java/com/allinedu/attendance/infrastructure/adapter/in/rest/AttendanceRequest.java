package com.allinedu.attendance.infrastructure.adapter.in.rest;

import com.allinedu.attendance.domain.model.AttendanceMark;
import com.allinedu.attendance.domain.model.EstadoAsistencia;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.time.LocalDate;
import java.util.List;

public record AttendanceRequest(
        @NotNull LocalDate date,
        @NotEmpty @Valid List<AttendanceEntry> attendance) {

    public List<AttendanceMark> toMarks() {
        return attendance.stream().map(AttendanceEntry::toMark).toList();
    }

    public record AttendanceEntry(
            @NotNull Long studentId,
            Boolean present,
            @Pattern(regexp = "PRESENTE|AUSENTE|TARDANZA", message = "debe ser PRESENTE, AUSENTE o TARDANZA")
            String status) {

        @AssertTrue(message = "Indica el estado de asistencia del alumno")
        public boolean isStatusGiven() {
            return status != null || present != null;
        }

        AttendanceMark toMark() {
            EstadoAsistencia estado = status != null
                    ? EstadoAsistencia.valueOf(status)
                    : Boolean.TRUE.equals(present) ? EstadoAsistencia.PRESENTE : EstadoAsistencia.AUSENTE;
            return new AttendanceMark(studentId, estado);
        }
    }
}
