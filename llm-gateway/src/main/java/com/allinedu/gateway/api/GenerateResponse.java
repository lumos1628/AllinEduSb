package com.allinedu.gateway.api;

public record GenerateResponse(String text, String model, int attempts, long durationMs) {
}
