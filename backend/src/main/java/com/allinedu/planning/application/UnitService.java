package com.allinedu.planning.application;

import com.allinedu.planning.domain.model.UnitDetail;
import com.allinedu.planning.domain.model.UnitDocument;
import com.allinedu.planning.domain.port.in.UnitUseCase;
import com.allinedu.planning.domain.port.out.UnitRepositoryPort;
import com.allinedu.shared.domain.exception.NotFoundException;

public class UnitService implements UnitUseCase {

    private final UnitRepositoryPort units;
    private final UnitAccessPolicy access;

    public UnitService(UnitRepositoryPort units, UnitAccessPolicy access) {
        this.units = units;
        this.access = access;
    }

    @Override
    public UnitDetail getUnit(Long teacherId, Long unitId) {
        access.requireAccess(teacherId, unitId);
        return units.findUnit(unitId)
                .orElseThrow(() -> new NotFoundException("Unidad no encontrada"));
    }

    @Override
    public UnitDocument getUnitDocument(Long teacherId, Long unitId) {
        access.requireAccess(teacherId, unitId);
        return units.findUnitDocument(unitId)
                .orElseThrow(() -> new NotFoundException("Unidad no encontrada"));
    }
}
