package com.allinedu.planning.domain.port.in;

import com.allinedu.planning.domain.model.UnitDetail;
import com.allinedu.planning.domain.model.UnitDocument;

public interface UnitUseCase {

    UnitDetail getUnit(Long teacherId, Long unitId);

    UnitDocument getUnitDocument(Long teacherId, Long unitId);
}
