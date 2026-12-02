package com.allinedu.attendance.infrastructure.adapter.out.school;

import com.allinedu.attendance.domain.model.EnrolledStudent;
import com.allinedu.attendance.domain.port.out.SectionRosterPort;
import com.allinedu.school.domain.port.in.SectionAccessUseCase;
import com.allinedu.school.domain.port.in.StudentUseCase;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
class SchoolRosterAdapter implements SectionRosterPort {

    private final SectionAccessUseCase sections;
    private final StudentUseCase students;

    SchoolRosterAdapter(SectionAccessUseCase sections, StudentUseCase students) {
        this.sections = sections;
        this.students = students;
    }

    @Override
    public void requireAssigned(Long teacherId, Long sectionId) {
        sections.requireAssigned(teacherId, sectionId);
    }

    @Override
    public List<EnrolledStudent> enrolledStudents(Long teacherId, Long sectionId) {
        return students.studentsOfSection(teacherId, sectionId).stream()
                .map(student -> new EnrolledStudent(student.id(), student.name()))
                .toList();
    }
}
