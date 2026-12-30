package tn.esprit.educonnect.studentservice.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;

import java.util.Collection;
import java.util.List;
import java.util.Map;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> {})
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                .authorizeHttpRequests(auth -> auth

                        .requestMatchers(
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/v3/api-docs/**",
                                "/actuator/health"
                        ).permitAll()

                        .requestMatchers(HttpMethod.GET,
                                "/api/etudiants",
                                "/api/etudiants/matricule/**")
                        .hasAnyRole(
                                "ADMIN",
                                "ENSEIGNANT",
                                "RESPONSABLE_UNIVERSITAIRE"
                        )

                        .requestMatchers(HttpMethod.GET,
                                "/api/etudiants/{id}",
                                "/api/etudiants/{id}/dossier",
                                "/api/etudiants/{id}/examens")
                        .access((authentication, context) -> {

                            var user = authentication.get();

                            boolean staff = user.getAuthorities()
                                    .stream()
                                    .anyMatch(a -> List.of(
                                            "ROLE_ADMIN",
                                            "ROLE_ENSEIGNANT",
                                            "ROLE_RESPONSABLE_UNIVERSITAIRE"
                                    ).contains(a.getAuthority()));

                            if (staff) {
                                return new AuthorizationDecision(true);
                            }

                            if (user instanceof JwtAuthenticationToken jwt) {

                                boolean student = user.getAuthorities()
                                        .stream()
                                        .anyMatch(a -> List.of(
                                                "ROLE_STUDENT",
                                                "ROLE_ETUDIANT"
                                        ).contains(a.getAuthority()));

                                Object studentId =
                                        jwt.getToken().getClaim("etudiantId");

                                if (studentId == null) {
                                    studentId =
                                            jwt.getToken().getClaim("studentId");
                                }

                                return new AuthorizationDecision(
                                        student &&
                                                studentId != null &&
                                                studentId.toString().equals(
                                                        context.getVariables().get("id"))
                                );
                            }

                            return new AuthorizationDecision(false);
                        })

                        .requestMatchers(
                                "/api/etudiants",
                                "/api/etudiants/**",
                                "/api/dossiers",
                                "/api/dossiers/**")
                        .hasAnyRole(
                                "ADMIN",
                                "RESPONSABLE_UNIVERSITAIRE"
                        )

                        .anyRequest().denyAll()
                )

                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(
                                jwtAuthenticationConverter())));

        return http.build();
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtAuthenticationConverter converter =
                new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(jwt -> {

            Map<String, Object> realmAccess =
                    jwt.getClaimAsMap("realm_access");

            if (realmAccess == null ||
                    !(realmAccess.get("roles")
                            instanceof Collection<?> roles)) {
                return List.of();
            }

            return roles.stream()
                    .<GrantedAuthority>map(role ->
                            new SimpleGrantedAuthority(
                                    "ROLE_" + role.toString()))
                    .toList();
        });

        return converter;
    }
}