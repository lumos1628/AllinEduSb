package com.allinedu.assistant.infrastructure.adapter.in.rest;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Mensaje del docente y la pantalla desde la que escribe. */
public record AssistantMessageRequest(
        @NotBlank(message = "El mensaje es obligatorio")
        @Size(max = 1000, message = "El mensaje no puede superar los 1000 caracteres")
        String message,
        @NotBlank(message = "La pantalla es obligatoria")
        String screen) {
}
