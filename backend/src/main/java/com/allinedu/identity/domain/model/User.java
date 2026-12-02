package com.allinedu.identity.domain.model;

import java.util.Objects;

/**
 * Cuenta de usuario tal como la necesita el login: persona + cuenta + rol vigente.
 * Modelo de dominio PURO; la versión JPA vive en infrastructure.adapter.out.persistence.
 */
public record User(
        Long id,
        String name,
        String email,
        String passwordHash,
        AccountStatus status,
        Role role,
        RoleScope roleScope,
        Short educationLevelId,
        Long supervisorUserId) {

    public User {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(email, "email");
        Objects.requireNonNull(passwordHash, "passwordHash");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(role, "role");
    }

    /** Regla: una cuenta invitada, bloqueada o revocada no entra, aunque la contraseña sea correcta. */
    public boolean canLogIn() {
        return status == AccountStatus.ACTIVA;
    }

    public AuthenticatedUser toAuthenticated() {
        return new AuthenticatedUser(id, name, email, role, roleScope, educationLevelId, supervisorUserId);
    }
}
