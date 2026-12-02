package com.allinedu.shared.domain.exception;

/**
 * Una regla de negocio impide la operación (p. ej. falta la conclusión descriptiva). Se traduce a HTTP 400.
 */
public class BusinessRuleException extends DomainException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
