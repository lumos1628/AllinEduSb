package com.allinedu.closure.domain.port.in;

import com.allinedu.closure.domain.model.BimesterClosure;
import com.allinedu.closure.domain.model.MarkEntry;

public interface ClosureUseCase {

    BimesterClosure getClosure(Long teacherId, Long sectionId);

    BimesterClosure saveMark(Long teacherId, Long sectionId, MarkEntry mark);
}
