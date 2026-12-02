package com.allinedu.identity.infrastructure.config;

import com.allinedu.identity.application.LoginService;
import com.allinedu.identity.domain.port.in.LoginUseCase;
import com.allinedu.identity.domain.port.out.PasswordHasherPort;
import com.allinedu.identity.domain.port.out.TokenIssuerPort;
import com.allinedu.identity.domain.port.out.UserRepositoryPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Conecta las piezas del módulo identity: crea los services con `new` y les entrega los adaptadores (Lab 10). */
@Configuration
class IdentityBeanConfig {

    @Bean
    LoginUseCase loginUseCase(UserRepositoryPort users, PasswordHasherPort passwordHasher, TokenIssuerPort tokenIssuer) {
        return new LoginService(users, passwordHasher, tokenIssuer);
    }
}
