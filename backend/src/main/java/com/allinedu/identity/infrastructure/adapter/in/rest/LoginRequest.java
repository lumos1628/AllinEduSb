package com.allinedu.identity.infrastructure.adapter.in.rest;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** DTO de entrada del login (mismo JSON que envía la web). */
public record LoginRequest(
        @NotBlank @Email String email,
        @NotBlank String password) {
}
