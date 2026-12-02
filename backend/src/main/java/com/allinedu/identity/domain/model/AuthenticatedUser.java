package com.allinedu.identity.domain.model;

import java.util.Objects;

/**
 * Quién hace la petición. Es lo que los demás módulos reciben del usuario autenticado
 * (en los controllers, con @AuthenticationPrincipal). Nunca lleva la contraseña.
 *
 * @param id               id de la cuenta (cuentas_usuario.id)
 * @param roleScope        solo para DIRECTOR: si dirige toda la IE o un nivel
 * @param educationLevelId nivel educativo cuando el alcance es NIVEL_EDUCATIVO
 * @param supervisorUserId a quién reporta (p. ej. la secretaria a su director)
 */
public record AuthenticatedUser(
        Long id,
        String name,
        String email,
        Role role,
        RoleScope roleScope,
        Short educationLevelId,
        Long supervisorUserId) {

    public AuthenticatedUser {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(email, "email");
        Objects.requireNonNull(role, "role");
    }
}
