package com.allinedu.identity.domain.port.in;

import com.allinedu.identity.domain.model.Session;

/** PUERTO DE ENTRADA: iniciar sesión con correo y contraseña. */
public interface LoginUseCase {

    /** @throws com.allinedu.shared.domain.exception.UnauthorizedException si las credenciales no sirven */
    Session login(String email, String password);
}
