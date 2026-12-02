package com.allinedu.drafting.domain.port.out;

import com.allinedu.drafting.domain.model.DraftJob;

/**
 * Estado de las preparaciones en lote. En memoria a propósito: si el servidor se
 * reinicia, las sesiones ya generadas quedan guardadas y el docente vuelve a pulsar.
 */
public interface DraftJobStorePort {

    boolean running(Long unitId);

    /** Crea el avance de la unidad si no hay otro en curso. false si ya estaba corriendo. */
    boolean startIfIdle(Long unitId, int total);

    void markCurrent(Long unitId, Long sessionId);

    void markDone(Long unitId);

    void markFailed(Long unitId);

    void finish(Long unitId);

    /** Foto del avance; si la unidad nunca se preparó, devuelve un job detenido. */
    DraftJob snapshot(Long unitId, int pending);
}
