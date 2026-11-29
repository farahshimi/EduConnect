package tn.esprit.educonnect.examservice.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Collection;
import java.util.Locale;

/**
 * Accès centralisé à l'utilisateur authentifié et à ses rôles.
 * Aucun identifiant fourni par le frontend n'est utilisé comme source de vérité.
 */
@Service
public class CurrentUserService {

    public Authentication getAuthentication() {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    /**
     * Retourne le JWT courant s'il existe (profil Keycloak ou dev).
     */
    public Jwt getJwt() {
        Authentication authentication = getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        if (authentication instanceof JwtAuthenticationToken jwtAuthenticationToken) {
            return jwtAuthenticationToken.getToken();
        }
        if (authentication.getPrincipal() instanceof Jwt jwt) {
            return jwt;
        }
        return null;
    }

    public String getSubject() {
        Jwt jwt = getJwt();
        return jwt == null ? null : jwt.getSubject();
    }

    public String getClaimAsString(String nom) {
        Jwt jwt = getJwt();
        if (jwt == null) {
            return null;
        }
        Object valeur = jwt.getClaim(nom);
        return valeur == null ? null : String.valueOf(valeur);
    }

    public Long getClaimAsLong(String nom) {
        Jwt jwt = getJwt();
        if (jwt == null) {
            return null;
        }
        Object valeur = jwt.getClaim(nom);
        if (valeur instanceof Number nombre) {
            return nombre.longValue();
        }
        if (valeur instanceof String texte && !texte.isBlank()) {
            try {
                return Long.parseLong(texte.trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    public boolean hasRole(String role) {
        Authentication authentication = getAuthentication();
        if (authentication == null || authentication.getAuthorities() == null) {
            return false;
        }
        String attendu = role.startsWith("ROLE_") ? role : "ROLE_" + role;
        Collection<? extends GrantedAuthority> authorities = authentication.getAuthorities();
        return authorities.stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(a -> a != null && a.equalsIgnoreCase(attendu));
    }

    public boolean hasAnyRole(String... roles) {
        return Arrays.stream(roles).anyMatch(this::hasRole);
    }

    public boolean isEtudiant() {
        return hasRole("ETUDIANT");
    }

    public boolean isEnseignant() {
        return hasRole("ENSEIGNANT");
    }

    public boolean isAdmin() {
        return hasRole("ADMIN");
    }

    /**
     * Personnel autorisé à gérer les examens et les résultats.
     */
    public boolean isStaff() {
        return isEnseignant() || isAdmin() || hasRole("RESPONSABLE_UNIVERSITAIRE");
    }

    public String getUsername() {
        Authentication authentication = getAuthentication();
        if (authentication == null) {
            return null;
        }
        Jwt jwt = getJwt();
        if (jwt != null) {
            String preferredUsername = jwt.getClaimAsString("preferred_username");
            if (preferredUsername != null && !preferredUsername.isBlank()) {
                return preferredUsername;
            }
        }
        return authentication.getName();
    }

    /**
     * Normalise un rôle Keycloak (majuscules, préfixe ROLE_).
     */
    public static String normaliserRole(String role) {
        if (role == null || role.isBlank()) {
            return "";
        }
        String valeur = role.trim().toUpperCase(Locale.ROOT);
        return valeur.startsWith("ROLE_") ? valeur : "ROLE_" + valeur;
    }
}
