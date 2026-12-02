package com.allinedu.gateway.provider;

/** Texto devuelto por el proveedor, ya extraído y sin metadatos propios de Gemini. */
public record LlmResult(String text) {
}
