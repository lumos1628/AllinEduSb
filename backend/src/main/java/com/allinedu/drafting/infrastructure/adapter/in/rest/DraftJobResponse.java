package com.allinedu.drafting.infrastructure.adapter.in.rest;

import com.allinedu.drafting.domain.model.DraftJob;

/**
 * Cómo va la preparación de una unidad en lote. Mismo contrato JSON que la web ya usa.
 *
 * @param running          true mientras se generan sesiones
 * @param total            sesiones que entraron en esta preparación
 * @param done             las que ya tienen borrador
 * @param failed           las que no se pudieron generar (quedan vacías para reintentar)
 * @param currentSessionId la que se está generando ahora, o null
 * @param pending          sesiones de la unidad que hoy siguen sin secuencia
 */
public record DraftJobResponse(boolean running, int total, int done, int failed, Long currentSessionId,
                               int pending) {

    public static DraftJobResponse from(DraftJob job) {
        return new DraftJobResponse(job.running(), job.total(), job.done(), job.failed(),
                job.currentSessionId(), job.pending());
    }
}
