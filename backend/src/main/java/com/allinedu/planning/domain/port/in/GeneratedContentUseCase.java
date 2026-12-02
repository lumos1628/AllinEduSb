package com.allinedu.planning.domain.port.in;

import com.allinedu.planning.domain.model.GeneratedContent;

/**
 * Puerto público para que drafting reemplace el contenido de una sesión con un
 * borrador generado. La autoría y el estado (GENERADA, BORRADOR, sin aprobar)
 * son reglas de planning.
 */
public interface GeneratedContentUseCase {

    void replaceWithGenerated(Long sessionId, Long unitId, GeneratedContent content);
}
