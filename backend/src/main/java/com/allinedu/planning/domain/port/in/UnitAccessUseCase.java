package com.allinedu.planning.domain.port.in;

/** Acceso a una unidad: existe y está asignada al docente. Una unidad ajena responde 404. */
public interface UnitAccessUseCase {

    void requireAccess(Long teacherId, Long unitId);
}
