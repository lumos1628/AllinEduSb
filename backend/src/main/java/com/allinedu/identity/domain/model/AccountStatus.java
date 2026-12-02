package com.allinedu.identity.domain.model;

/** Estado de la cuenta (columna cuentas_usuario.estado). Solo una cuenta ACTIVA puede iniciar sesión. */
public enum AccountStatus {
    INVITADA,
    ACTIVA,
    BLOQUEADA,
    REVOCADA
}
