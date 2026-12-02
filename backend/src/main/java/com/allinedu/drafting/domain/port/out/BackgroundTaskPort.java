package com.allinedu.drafting.domain.port.out;

/** Ejecuta la preparación de la unidad fuera del hilo de la petición. */
public interface BackgroundTaskPort {

    void run(Runnable task);
}
