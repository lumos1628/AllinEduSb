package com.allinedu.shared.domain.exception;

/**
 * Algo que se pidió no existe (sección, sesión, estudiante…). Se traduce a HTTP 404.
 */
public class NotFoundException extends DomainException {

    public NotFoundException(String message) {
        super(message);
    }
}
