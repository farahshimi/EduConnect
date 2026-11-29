package tn.esprit.educonnect.examservice.config;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.educonnect.examservice.exception.BadRequestException;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Génération de jetons JWT de développement (profil {@code dev} uniquement).
 *
 * <p>Cet endpoint n'existe jamais en production : il est conditionné par le
 * profil Spring {@code dev} et par {@code educonnect.security.dev-token-enabled}.
 * Il permet de tester l'API sans instance Keycloak.</p>
 */
@RestController
@RequestMapping("/api/dev")
@Profile("dev")
@ConditionalOnProperty(
        name = "educonnect.security.dev-token-enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class DevTokenController {

    private static final Set<String> ROLES_AUTORISES = Set.of(
            "ETUDIANT", "ENSEIGNANT", "ADMIN", "RESPONSABLE_UNIVERSITAIRE"
    );
    private static final long DUREE_VALIDITE_SECONDES = 3600L;

    private final byte[] secret;

    public DevTokenController(@Value("${educonnect.security.jwt.secret}") String secret) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("Le secret JWT de développement doit contenir au moins 32 octets.");
        }
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
    }

    @PostMapping("/token")
    @ResponseStatus(HttpStatus.CREATED)
    public DevTokenResponse genererToken(@RequestBody(required = false) DevTokenRequest request) {
        DevTokenRequest demande = request == null
                ? new DevTokenRequest(null, "ETUDIANT", null, null)
                : request;

        String role = demande.role() == null ? "ETUDIANT" : demande.role().trim().toUpperCase(Locale.ROOT);
        role = role.startsWith("ROLE_") ? role.substring(5) : role;
        if (!ROLES_AUTORISES.contains(role)) {
            throw new BadRequestException(
                    "ROLE_INVALIDE",
                    "Rôle de développement inconnu. Valeurs autorisées : " + ROLES_AUTORISES,
                    Map.of("role", demande.role())
            );
        }

        String username = (demande.username() == null || demande.username().isBlank())
                ? "dev-" + role.toLowerCase(Locale.ROOT)
                : demande.username().trim();

        Instant maintenant = Instant.now();
        JWTClaimsSet.Builder claims = new JWTClaimsSet.Builder()
                .subject(username)
                .issuer("educonnect-dev")
                .issueTime(Date.from(maintenant))
                .expirationTime(Date.from(maintenant.plusSeconds(DUREE_VALIDITE_SECONDES)))
                .jwtID(UUID.randomUUID().toString())
                .claim("preferred_username", username)
                .claim("realm_access", Map.of("roles", List.of(role)))
                .claim("scope", "openid profile email");

        if (demande.etudiantId() != null) {
            claims.claim("etudiantId", demande.etudiantId());
        }
        if (demande.classe() != null && !demande.classe().isBlank()) {
            claims.claim("classe", demande.classe().trim());
        }

        try {
            SignedJWT jwt = new SignedJWT(
                    new JWSHeader.Builder(JWSAlgorithm.HS256).type(JOSEObjectType.JWT).build(),
                    claims.build()
            );
            jwt.sign(new MACSigner(secret));
            return new DevTokenResponse(
                    jwt.serialize(),
                    "Bearer",
                    DUREE_VALIDITE_SECONDES,
                    role,
                    demande.etudiantId(),
                    demande.classe()
            );
        } catch (JOSEException ex) {
            throw new IllegalStateException("Impossible de signer le jeton de développement.", ex);
        }
    }

    public record DevTokenRequest(
            String username,
            String role,
            Long etudiantId,
            String classe
    ) {
    }

    public record DevTokenResponse(
            String accessToken,
            String tokenType,
            long expiresIn,
            String role,
            Long etudiantId,
            String classe
    ) {
    }
}
