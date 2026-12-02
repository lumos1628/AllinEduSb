package com.allinedu.attendance.domain.port.out;

import com.allinedu.attendance.domain.model.EnrolledStudent;
import java.util.List;

public interface SectionRosterPort {

    void requireAssigned(Long teacherId, Long sectionId);

    List<EnrolledStudent> enrolledStudents(Long teacherId, Long sectionId);
}
