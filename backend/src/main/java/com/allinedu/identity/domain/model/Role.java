package com.allinedu.identity.domain.model;

/**
 * Rol con el que la cuenta entra al sistema. El orden importa: si una cuenta tiene varios
 * roles vigentes, se usa el primero de esta lista.
 */
public enum Role {
    DOCENTE,
    DIRECTOR,
    APODERADO,
    ESTUDIANTE,
    ADMINISTRADOR,
    SECRETARIA
}
