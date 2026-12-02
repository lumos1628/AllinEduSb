package com.allinedu.identity.application;

import com.allinedu.identity.domain.model.AuthenticatedUser;
import com.allinedu.identity.domain.model.Session;
import com.allinedu.identity.domain.model.User;
import com.allinedu.identity.domain.port.in.LoginUseCase;
import com.allinedu.identity.domain.port.out.PasswordHasherPort;
import com.allinedu.identity.domain.port.out.TokenIssuerPort;
import com.allinedu.identity.domain.port.out.UserRepositoryPort;
import com.allinedu.shared.domain.exception.UnauthorizedException;

/**
 * Caso de uso: iniciar sesión. Java puro (sin @Service): lo crea IdentityBeanConfig.
 * <p>
 * Ante cualquier falla responde lo mismo ("Credenciales inválidas") para no revelar
 * si el correo existe o si la cuenta está bloqueada.
 */
public class LoginService implements LoginUseCase {

    static final String INVALID_CREDENTIALS = "Credenciales inválidas";

    private final UserRepositoryPort users;
    private final PasswordHasherPort passwordHasher;
    private final TokenIssuerPort tokenIssuer;

    public LoginService(UserRepositoryPort users, PasswordHasherPort passwordHasher, TokenIssuerPort tokenIssuer) {
        this.users = users;
        this.passwordHasher = passwordHasher;
        this.tokenIssuer = tokenIssuer;
    }

    @Override
    public Session login(String email, String password) {
        User user = users.findByEmail(email.strip())
                .filter(found -> passwordHasher.matches(password, found.passwordHash()))
                .filter(User::canLogIn)
                .orElseThrow(() -> new UnauthorizedException(INVALID_CREDENTIALS));

        AuthenticatedUser authenticated = user.toAuthenticated();
        return new Session(tokenIssuer.issue(authenticated), authenticated);
    }
}
