package com.allinedu.drafting.domain.port.in;

import com.allinedu.drafting.domain.model.DraftJob;

/**
 * El telar: genera borradores de sesión, los revisa con reglas fijas y deja al docente
 * los nudos que tiene que mirar. Todo lo generado nace sin aprobar (Regla 0a).
 */
public interface DraftUseCase {

    /**
     * Propone (o rehace) la sesión completa. Se puede pedir mientras el docente no haya
     * escrito nada en ella; las respuestas "Cámbialo" a los nudos y el texto de la petición
     * van al generador como indicaciones.
     */
    void generateDraft(Long teacherId, Long sessionId, String indications);

    /** Prepara en segundo plano todas las sesiones de la unidad que no tienen secuencia. */
    DraftJob prepareUnit(Long teacherId, Long unitId);

    /** Cómo va la preparación de la unidad. */
    DraftJob getUnitJob(Long teacherId, Long unitId);

    /** El docente responde un nudo: "Está bien" o "Cámbialo" (y opcionalmente lo recuerda en "Mi aula"). */
    void answerKnot(Long teacherId, Long sessionId, Long knotId, String answer, String text, boolean remember);

    String getClassroom(Long teacherId);

    String saveClassroom(Long teacherId, String text);
}
