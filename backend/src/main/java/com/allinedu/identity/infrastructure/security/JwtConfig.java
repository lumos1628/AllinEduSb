package com.allinedu.identity.infrastructure.security;

import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/**
 * El mismo secreto firma (JwtEncoder, al hacer login) y verifica (JwtDecoder, en cada petición)
 * los tokens con HMAC-SHA256. Todo con Spring Security: sin librerías JWT de terceros.
 */
@Configuration
class JwtConfig {

    private final SecretKey key;

    JwtConfig(JwtProperties properties) {
        this.key = new SecretKeySpec(properties.secret().getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder() {
        return NimbusJwtEncoder.withSecretKey(key).algorithm(MacAlgorithm.HS256).build();
    }

    @Bean
    JwtDecoder jwtDecoder() {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        // Además de la firma y la expiración, exige que el token lo haya emitido AllinEdu.
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(JwtClaimNames.ISSUER));
        return decoder;
    }
}
