package com.allinedu.shared.domain.exception;

/**
 * El generador de borradores no respondió o devolvió algo inutilizable. Se traduce a HTTP 503.
 */
public class GeneratorUnavailableException extends DomainException {

    public GeneratorUnavailableException(String message) {
        super(message);
    }
}
