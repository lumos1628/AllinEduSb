package com.allinedu.school.domain.port.in;

import com.allinedu.school.domain.model.Student;
import java.util.List;

public interface StudentUseCase {

    List<Student> studentsOfSection(Long teacherId, Long sectionId);
}
