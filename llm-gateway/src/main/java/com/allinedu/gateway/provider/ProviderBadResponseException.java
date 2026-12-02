package com.allinedu.gateway.provider;

/** El proveedor respondió, pero no con texto utilizable. */
public class ProviderBadResponseException extends RuntimeException {

    public ProviderBadResponseException(String message) {
        super(message);
    }

    public ProviderBadResponseException(String message, Throwable cause) {
        super(message, cause);
    }
}
