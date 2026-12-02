package com.allinedu.attendance.application;

import com.allinedu.attendance.domain.model.Attendance;
import com.allinedu.attendance.domain.model.AttendanceMark;
import com.allinedu.attendance.domain.model.EnrolledStudent;
import com.allinedu.attendance.domain.model.EstadoJornada;
import com.allinedu.attendance.domain.model.Jornada;
import com.allinedu.attendance.domain.port.in.AttendanceUseCase;
import com.allinedu.attendance.domain.port.out.AttendanceRepositoryPort;
import com.allinedu.attendance.domain.port.out.SectionRosterPort;
import com.allinedu.shared.domain.exception.NotFoundException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class AttendanceService implements AttendanceUseCase {

    private final AttendanceRepositoryPort repository;
    private final SectionRosterPort roster;
    private final Clock clock;

    public AttendanceService(AttendanceRepositoryPort repository, SectionRosterPort roster, Clock clock) {
        this.repository = repository;
        this.roster = roster;
        this.clock = clock;
    }

    @Override
    public List<Attendance> takeAttendance(Long teacherId, Long sectionId, LocalDate date,
                                           List<AttendanceMark> marks) {
        roster.requireAssigned(teacherId, sectionId);
        Map<Long, EnrolledStudent> enrolled = roster.enrolledStudents(teacherId, sectionId).stream()
                .collect(Collectors.toMap(EnrolledStudent::id, Function.identity(), (existente, nuevo) -> existente));

        List<Attendance> registros = deduplicate(marks).stream()
                .map(mark -> toAttendance(mark, date, enrolled))
                .toList();

        Jornada jornada = new Jornada(null, sectionId, date, EstadoJornada.CONFIRMADA, registros);
        Jornada saved = repository.save(jornada, teacherId, clock.instant());
        return saved.registros();
    }

    @Override
    public List<Attendance> getAttendance(Long teacherId, Long sectionId, LocalDate date) {
        roster.requireAssigned(teacherId, sectionId);
        return repository.findBySectionAndDate(sectionId, date)
                .map(Jornada::registros)
                .orElse(List.of());
    }

    private static Attendance toAttendance(AttendanceMark mark, LocalDate date,
                                           Map<Long, EnrolledStudent> enrolled) {
        EnrolledStudent student = enrolled.get(mark.studentId());
        if (student == null) {
            throw new NotFoundException("El alumno no está matriculado en esta sección");
        }
        return new Attendance(student.id(), student.name(), date, mark.status());
    }

    private static List<AttendanceMark> deduplicate(List<AttendanceMark> marks) {
        Map<Long, AttendanceMark> byStudent = new LinkedHashMap<>();
        for (AttendanceMark mark : marks) {
            byStudent.put(mark.studentId(), mark);
        }
        return List.copyOf(byStudent.values());
    }
}
