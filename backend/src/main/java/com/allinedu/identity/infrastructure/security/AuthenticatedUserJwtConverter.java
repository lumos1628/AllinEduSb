package com.allinedu.identity.infrastructure.security;

import com.allinedu.identity.domain.model.AuthenticatedUser;
import com.allinedu.identity.domain.model.Role;
import com.allinedu.identity.domain.model.RoleScope;
import java.util.List;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/**
 * Convierte el JWT ya verificado en el usuario autenticado. Gracias a esto los controllers reciben
 * {@code @AuthenticationPrincipal AuthenticatedUser} y @PreAuthorize("hasRole('DOCENTE')") funciona.
 * <p>
 * Todo sale de los claims del token: no se consulta la base en cada petición.
 */
@Component
class AuthenticatedUserJwtConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        AuthenticatedUser user = new AuthenticatedUser(
                longClaim(jwt, JwtClaimNames.USER_ID),
                jwt.getClaimAsString(JwtClaimNames.NAME),
                jwt.getSubject(),
                Role.valueOf(jwt.getClaimAsString(JwtClaimNames.ROLE)),
                jwt.hasClaim(JwtClaimNames.ROLE_SCOPE)
                        ? RoleScope.valueOf(jwt.getClaimAsString(JwtClaimNames.ROLE_SCOPE)) : null,
                jwt.hasClaim(JwtClaimNames.EDUCATION_LEVEL_ID)
                        ? longClaim(jwt, JwtClaimNames.EDUCATION_LEVEL_ID).shortValue() : null,
                jwt.hasClaim(JwtClaimNames.SUPERVISOR_USER_ID)
                        ? longClaim(jwt, JwtClaimNames.SUPERVISOR_USER_ID) : null);
        var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + user.role().name()));
        return UsernamePasswordAuthenticationToken.authenticated(user, jwt, authorities);
    }

    private static Long longClaim(Jwt jwt, String name) {
        Object value = jwt.getClaim(name);
        return value == null ? null : ((Number) value).longValue();
    }
}
