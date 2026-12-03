package com.allinedu.gateway.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Un turno de la conversación que llega desde el cliente. */
public record TurnRequest(
        @NotBlank(message = "El rol es obligatorio")
        @Pattern(regexp = "user|assistant", message = "El rol debe ser user o assistant")
        String role,
        @NotBlank(message = "El texto es obligatorio")
        @Size(max = 8000, message = "El texto no puede superar los 8000 caracteres")
        String text) {
}
