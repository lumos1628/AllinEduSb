package com.allinedu.planning.domain.port.out;

import com.allinedu.planning.domain.model.UnitDetail;
import com.allinedu.planning.domain.model.UnitDocument;
import java.util.List;
import java.util.Optional;

public interface UnitRepositoryPort {

    List<Long> findUnitSectionIds(Long unitId);

    Optional<UnitDetail> findUnit(Long unitId);

    Optional<UnitDocument> findUnitDocument(Long unitId);
}
