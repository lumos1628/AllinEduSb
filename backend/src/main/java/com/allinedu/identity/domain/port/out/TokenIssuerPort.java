package com.allinedu.identity.domain.port.out;

import com.allinedu.identity.domain.model.AuthenticatedUser;

/** PUERTO DE SALIDA: emitir el token de sesión. La implementación (JWT de Spring Security) vive en infraestructura. */
public interface TokenIssuerPort {

    String issue(AuthenticatedUser user);
}
