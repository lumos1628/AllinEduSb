package com.allinedu.identity.infrastructure.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.allinedu.identity.domain.model.AuthenticatedUser;
import com.allinedu.identity.domain.model.Role;
import com.allinedu.identity.domain.model.RoleScope;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

class AuthenticatedUserJwtConverterTest {

    private final AuthenticatedUserJwtConverter converter = new AuthenticatedUserJwtConverter();

    @Test
    void arma_el_usuario_autenticado_y_su_rol_desde_los_claims() {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "HS256")
                .subject("director@allinedu.test")
                .issuedAt(Instant.parse("2026-11-30T10:00:00Z"))
                .claim(JwtClaimNames.USER_ID, 7L)
                .claim(JwtClaimNames.NAME, "Directora Demo")
                .claim(JwtClaimNames.ROLE, "DIRECTOR")
                .claim(JwtClaimNames.ROLE_SCOPE, "NIVEL_EDUCATIVO")
                .claim(JwtClaimNames.EDUCATION_LEVEL_ID, 2L)
                .build();

        var authentication = converter.convert(jwt);

        assertThat(authentication.getPrincipal()).isEqualTo(new AuthenticatedUser(
                7L, "Directora Demo", "director@allinedu.test", Role.DIRECTOR, RoleScope.NIVEL_EDUCATIVO, (short) 2, null));
        assertThat(authentication.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_DIRECTOR");
        assertThat(authentication.isAuthenticated()).isTrue();
    }
}
