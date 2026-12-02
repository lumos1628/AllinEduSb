package com.allinedu.identity.infrastructure.adapter.out.security;

import com.allinedu.identity.domain.port.out.PasswordHasherPort;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

/** ADAPTADOR del puerto PasswordHasherPort: BCrypt, el mismo formato con el que las semillas guardan las claves. */
@Component
class BCryptPasswordHasherAdapter implements PasswordHasherPort {

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Override
    public boolean matches(String rawPassword, String hashedPassword) {
        return encoder.matches(rawPassword, hashedPassword);
    }
}
