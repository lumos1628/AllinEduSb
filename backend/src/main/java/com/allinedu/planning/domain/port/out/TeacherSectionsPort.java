package com.allinedu.planning.domain.port.out;

import java.util.List;

public interface TeacherSectionsPort {

    List<Long> assignedSectionIds(Long teacherId);
}
