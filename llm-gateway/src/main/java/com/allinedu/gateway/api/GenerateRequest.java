package com.allinedu.gateway.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import tools.jackson.databind.JsonNode;

/**
 * Pedido neutro de generación. El schema (si viene) es un objeto JSON que se
 * pasa tal cual al proveedor; el gateway no interpreta su contenido.
 */
public record GenerateRequest(
        String system,
        @NotBlank(message = "El prompt es obligatorio")
        @Size(max = 60000, message = "El prompt no puede superar los 60000 caracteres")
        String prompt,
        @DecimalMin(value = "0.0", message = "La temperatura mínima es 0.0")
        @DecimalMax(value = "2.0", message = "La temperatura máxima es 2.0")
        Double temperature,
        JsonNode responseSchema,
        @Valid
        @Size(max = 40, message = "El historial admite como máximo 40 turnos")
        List<TurnRequest> history) {
}
