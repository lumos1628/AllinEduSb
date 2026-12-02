package com.allinedu.attendance.domain.port.in;

import com.allinedu.attendance.domain.model.Attendance;
import com.allinedu.attendance.domain.model.AttendanceMark;
import java.time.LocalDate;
import java.util.List;

public interface AttendanceUseCase {

    List<Attendance> takeAttendance(Long teacherId, Long sectionId, LocalDate date, List<AttendanceMark> marks);

    List<Attendance> getAttendance(Long teacherId, Long sectionId, LocalDate date);
}
