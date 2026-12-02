package com.allinedu.gateway.application;

/** Todos los modelos siguen saturados después de los reintentos. */
public class GeneratorBusyException extends RuntimeException {

    public GeneratorBusyException(String message) {
        super(message);
    }
}
