package com.allinedu.school.application;

import com.allinedu.school.domain.model.Student;
import com.allinedu.school.domain.port.in.StudentUseCase;
import com.allinedu.school.domain.port.out.SectionRepositoryPort;
import com.allinedu.school.domain.port.out.StudentRepositoryPort;
import com.allinedu.shared.domain.exception.NotFoundException;
import java.util.List;

public class StudentService implements StudentUseCase {

    private final SectionRepositoryPort sections;
    private final StudentRepositoryPort students;

    public StudentService(SectionRepositoryPort sections, StudentRepositoryPort students) {
        this.sections = sections;
        this.students = students;
    }

    @Override
    public List<Student> studentsOfSection(Long teacherId, Long sectionId) {
        sections.findAssignedToTeacher(teacherId, sectionId)
                .orElseThrow(() -> new NotFoundException("Sección no encontrada o no asignada"));
        return students.findBySectionId(sectionId);
    }
}
