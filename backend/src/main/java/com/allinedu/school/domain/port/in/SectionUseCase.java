package com.allinedu.school.domain.port.in;

import com.allinedu.school.domain.model.Section;
import java.util.List;

public interface SectionUseCase extends SectionAccessUseCase {

    List<Section> mySections(Long teacherId);
}
