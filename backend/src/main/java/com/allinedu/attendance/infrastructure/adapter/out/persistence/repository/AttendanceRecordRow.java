package com.allinedu.attendance.infrastructure.adapter.out.persistence.repository;

public interface AttendanceRecordRow {

    Long getStudentId();

    String getStudentName();

    String getStatus();
}
