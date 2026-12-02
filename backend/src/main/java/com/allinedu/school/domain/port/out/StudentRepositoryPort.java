package com.allinedu.school.domain.port.out;

import com.allinedu.school.domain.model.Student;
import java.util.List;

public interface StudentRepositoryPort {

    List<Student> findBySectionId(Long sectionId);
}
