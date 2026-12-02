package com.allinedu.attendance.infrastructure.adapter.in.rest;

import com.allinedu.attendance.domain.model.Attendance;
import java.time.LocalDate;

public record AttendanceResponse(
        Long studentId,
        String studentName,
        LocalDate date,
        boolean present,
        String status) {

    static AttendanceResponse from(Attendance attendance) {
        return new AttendanceResponse(
                attendance.studentId(),
                attendance.studentName(),
                attendance.date(),
                attendance.present(),
                attendance.status().name());
    }
}
