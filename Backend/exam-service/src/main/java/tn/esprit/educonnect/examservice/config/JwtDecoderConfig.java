package tn.esprit.educonnect.examservice.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.util.StringUtils;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

/**
 * Deux modes de validation JWT, strictement séparés :
 * <ul>
 *   <li>{@code keycloak} (défaut) : JWKS Keycloak + validation de l'issuer ;</li>
 *   <li>{@code dev} : secret HMAC local, uniquement pour le développement.</li>
 * </ul>
 */
@Configuration
public class JwtDecoderConfig {

    @Bean
    @ConditionalOnProperty(name = "educonnect.security.mode", havingValue = "keycloak", matchIfMissing = true)
    public JwtDecoder keycloakJwtDecoder(
            @Value("${educonnect.security.jwt.jwk-set-uri}") String jwkSetUri,
            @Value("${educonnect.security.jwt.issuer-uri:}") String issuerUri
    ) {
        if (!StringUtils.hasText(jwkSetUri)) {
            throw new IllegalStateException(
                    "educonnect.security.jwt.jwk-set-uri est obligatoire en mode keycloak.");
        }

        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
        if (StringUtils.hasText(issuerUri)) {
            OAuth2TokenValidator<Jwt> validators = new DelegatingOAuth2TokenValidator<>(
                    JwtValidators.createDefaultWithIssuer(issuerUri)
            );
            decoder.setJwtValidator(validators);
        }
        return decoder;
    }

    @Bean
    @ConditionalOnProperty(name = "educonnect.security.mode", havingValue = "dev")
    public JwtDecoder devJwtDecoder(@Value("${educonnect.security.jwt.secret:}") String secret) {
        if (!StringUtils.hasText(secret) || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "En mode dev, educonnect.security.jwt.secret doit contenir au moins 32 octets.");
        }
        SecretKey cle = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        return NimbusJwtDecoder.withSecretKey(cle)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
    }
}
