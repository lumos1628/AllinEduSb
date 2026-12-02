package com.allinedu.identity.infrastructure.adapter.out.security;

import com.allinedu.identity.domain.model.AuthenticatedUser;
import com.allinedu.identity.domain.port.out.TokenIssuerPort;
import com.allinedu.identity.infrastructure.security.JwtClaimNames;
import com.allinedu.identity.infrastructure.security.JwtProperties;
import java.time.Clock;
import java.time.Instant;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

/** ADAPTADOR del puerto TokenIssuerPort: emite el JWT con el JwtEncoder de Spring Security. */
@Component
class JwtTokenIssuerAdapter implements TokenIssuerPort {

    private final JwtEncoder encoder;
    private final JwtProperties properties;
    private final Clock clock;

    JwtTokenIssuerAdapter(JwtEncoder encoder, JwtProperties properties, Clock clock) {
        this.encoder = encoder;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    public String issue(AuthenticatedUser user) {
        Instant now = clock.instant();
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .issuer(JwtClaimNames.ISSUER)
                .subject(user.email())
                .issuedAt(now)
                .expiresAt(now.plus(properties.expiration()))
                .claim(JwtClaimNames.USER_ID, user.id())
                .claim(JwtClaimNames.NAME, user.name())
                .claim(JwtClaimNames.ROLE, user.role().name());
        if (user.roleScope() != null) {
            claims.claim(JwtClaimNames.ROLE_SCOPE, user.roleScope().name());
        }
        if (user.educationLevelId() != null) {
            claims.claim(JwtClaimNames.EDUCATION_LEVEL_ID, user.educationLevelId());
        }
        if (user.supervisorUserId() != null) {
            claims.claim(JwtClaimNames.SUPERVISOR_USER_ID, user.supervisorUserId());
        }
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims.build())).getTokenValue();
    }
}
