package com.allinedu.planning.application;

import com.allinedu.planning.domain.port.in.UnitAccessUseCase;
import com.allinedu.planning.domain.port.out.TeacherSectionsPort;
import com.allinedu.planning.domain.port.out.UnitRepositoryPort;
import com.allinedu.shared.domain.exception.NotFoundException;
import java.util.List;

public class UnitAccessPolicy implements UnitAccessUseCase {

    private static final String NOT_FOUND = "Unidad no encontrada o no asignada";

    private final UnitRepositoryPort units;
    private final TeacherSectionsPort teacherSections;

    public UnitAccessPolicy(UnitRepositoryPort units, TeacherSectionsPort teacherSections) {
        this.units = units;
        this.teacherSections = teacherSections;
    }

    @Override
    public void requireAccess(Long teacherId, Long unitId) {
        if (unitId == null) {
            throw new NotFoundException(NOT_FOUND);
        }
        List<Long> assigned = teacherSections.assignedSectionIds(teacherId);
        boolean accessible = units.findUnitSectionIds(unitId).stream().anyMatch(assigned::contains);
        if (!accessible) {
            throw new NotFoundException(NOT_FOUND);
        }
    }
}
