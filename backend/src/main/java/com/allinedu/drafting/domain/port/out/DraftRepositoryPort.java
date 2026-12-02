package com.allinedu.drafting.domain.port.out;

import com.allinedu.drafting.domain.model.DraftContext;
import com.allinedu.drafting.domain.model.WovenDraft;
import java.util.List;
import java.util.Optional;

/**
 * Lo que el telar necesita para leer su contexto, recorrer la unidad y recordar
 * lo que el docente contó de su aula. El contenido de la sesión no está aquí:
 * es de planning y se guarda por DraftSavePort + GeneratedContentUseCase.
 */
public interface DraftRepositoryPort {

    /**
     * Currículo, planificación, sesiones anteriores y "Mi aula" del docente para esta sesión.
     * Es un modelo de lectura: aunque cruza tablas de planning, su SQL vive en drafting
     * porque solo lo usa el generador. No se mueve a planning para no crear un ciclo.
     */
    Optional<DraftContext> findDraftContext(Long sessionId, Long teacherId);

    /**
     * Sesiones en borrador de la unidad que todavía no tienen secuencia, en orden. Una sesión
     * aprobada no entra al lote aunque esté vacía: esa decisión ya la tomó el docente.
     */
    List<Long> findSessionsWithoutSequence(Long unitId);

    /** Registra la respuesta del docente. false si el nudo no es de esa sesión o ya no está vigente. */
    boolean answerKnot(Long sessionId, Long knotId, String state, String answer, Long teacherId);

    /** "Mi aula" del docente; vacío si nunca la escribió. */
    String findClassroom(Long teacherId);

    void saveClassroom(Long teacherId, String text);

    /** Registra la generación y sus nudos. El contenido de la sesión lo guarda planning. */
    void saveGenerationAndKnots(Long sessionId, Long teacherId, WovenDraft woven);
}
