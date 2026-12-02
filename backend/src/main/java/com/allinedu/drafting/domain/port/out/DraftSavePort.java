package com.allinedu.drafting.domain.port.out;

import com.allinedu.drafting.domain.model.WovenDraft;

/**
 * Guarda un borrador completo en una sola transacción: primero el contenido en planning
 * (GeneratedContentUseCase) y después la generación y los nudos en drafting.
 */
public interface DraftSavePort {

    void save(Long sessionId, Long unitId, Long teacherId, WovenDraft woven);
}
