package com.allinedu.drafting.domain.port.out;

import com.allinedu.drafting.domain.model.DraftContext;
import com.allinedu.drafting.domain.model.GeneratedDraft;

/**
 * PUERTO: un servicio externo que propone la secuencia de una sesión.
 * El proveedor (Gemini a través del llm-gateway, Claude, un modelo local) es un
 * detalle de infraestructura.
 */
public interface SessionDraftGeneratorPort {

    /** false si el servidor no tiene el generador configurado. */
    boolean isAvailable();

    GeneratedDraft generate(DraftContext context);
}
