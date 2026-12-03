package com.allinedu.gateway.provider;

/**
 * Turno neutro de conversación: no menciona a ningún proveedor. Cada adaptador
 * decide cómo nombrar los roles en su propia API.
 */
public record LlmTurn(Role role, String text) {

    public enum Role {
        USER,
        ASSISTANT
    }
}
