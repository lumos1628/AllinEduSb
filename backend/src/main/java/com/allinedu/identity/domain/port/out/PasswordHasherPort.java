package com.allinedu.identity.domain.port.out;

/** PUERTO DE SALIDA: verificar contraseñas. La implementación (BCrypt) vive en infraestructura. */
public interface PasswordHasherPort {

    boolean matches(String rawPassword, String hashedPassword);
}
