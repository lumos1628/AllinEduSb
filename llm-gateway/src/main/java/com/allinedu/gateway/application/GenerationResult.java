package com.allinedu.gateway.application;

/** Resultado neutro de una generación; el controller lo convierte al contrato HTTP. */
public record GenerationResult(String text, String model, int attempts, long durationMs) {
}
