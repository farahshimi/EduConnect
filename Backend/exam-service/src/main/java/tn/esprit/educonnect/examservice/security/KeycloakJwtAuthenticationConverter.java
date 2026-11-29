package tn.esprit.educonnect.examservice.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Convertit les rôles Keycloak ({@code realm_access.roles} et
 * {@code resource_access.*.roles}) en autorités Spring Security préfixées par
 * {@code ROLE_}.
 */
@Component
public class KeycloakJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Set<String> roles = new LinkedHashSet<>();

        extraireRoles(jwt.getClaim("realm_access"), roles);
        extraireRoles(jwt.getClaim("roles"), roles);

        Object resourceAccess = jwt.getClaim("resource_access");
        if (resourceAccess instanceof Map<?, ?> clients) {
            for (Object client : clients.values()) {
                extraireRoles(client, roles);
            }
        }

        Collection<GrantedAuthority> authorities = new LinkedHashSet<>();
        roles.stream()
                .map(CurrentUserService::normaliserRole)
                .filter(role -> !role.isBlank())
                .map(SimpleGrantedAuthority::new)
                .forEach(authorities::add);

        Object scope = jwt.getClaim("scope");
        if (scope instanceof String scopeValue) {
            for (String valeur : scopeValue.split("\\s+")) {
                if (!valeur.isBlank()) {
                    authorities.add(new SimpleGrantedAuthority("SCOPE_" + valeur));
                }
            }
        }

        String nom = jwt.getClaimAsString("preferred_username");
        if (nom == null || nom.isBlank()) {
            nom = jwt.getSubject();
        }

        return new JwtAuthenticationToken(jwt, authorities, nom);
    }

    private void extraireRoles(Object claim, Set<String> roles) {
        if (claim instanceof Map<?, ?> map) {
            extraireRoles(map.get("roles"), roles);
            return;
        }
        if (claim instanceof Collection<?> collection) {
            for (Object role : collection) {
                if (role != null) {
                    roles.add(String.valueOf(role));
                }
            }
            return;
        }
        if (claim instanceof String texte && !texte.isBlank()) {
            roles.addAll(List.of(texte.split("[,\\s]+")));
        }
    }
}
