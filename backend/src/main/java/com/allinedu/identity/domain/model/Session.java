package com.allinedu.identity.domain.model;

/** Resultado de un login correcto: el token y el usuario al que pertenece. */
public record Session(String token, AuthenticatedUser user) {
}
