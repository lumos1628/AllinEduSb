package com.allinedu.gateway.application;

/** No hay API key o no hay modelos: el core mostrará que la generación no está configurada. */
public class GenerationNotConfiguredException extends RuntimeException {

    public GenerationNotConfiguredException(String message) {
        super(message);
    }
}
