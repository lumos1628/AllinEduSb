package com.allinedu.gateway.provider;

import tools.jackson.databind.JsonNode;

/**
 * Pedido neutro: no menciona Gemini ni pedagogía. Es todo lo que el gateway
 * necesita para pedir texto a cualquier proveedor.
 */
public record LlmRequest(
        String system,
        String prompt,
        double temperature,
        JsonNode responseSchema) {
}
