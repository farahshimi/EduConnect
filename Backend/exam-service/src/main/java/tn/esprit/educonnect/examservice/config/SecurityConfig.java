package tn.esprit.educonnect.examservice.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import tn.esprit.educonnect.examservice.security.KeycloakJwtAuthenticationConverter;
import tn.esprit.educonnect.examservice.security.RestAccessDeniedHandler;
import tn.esprit.educonnect.examservice.security.RestAuthenticationEntryPoint;

import java.util.Arrays;
import java.util.List;

/**
 * Configuration Spring Security : resource server JWT, rôles Keycloak et
 * règles d'accès de l'API.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private static final String[] STAFF = {"ENSEIGNANT", "ADMIN", "RESPONSABLE_UNIVERSITAIRE"};

    private final KeycloakJwtAuthenticationConverter jwtAuthenticationConverter;
    private final RestAuthenticationEntryPoint authenticationEntryPoint;
    private final RestAccessDeniedHandler accessDeniedHandler;

    @Value("${educonnect.security.h2-console-permit:false}")
    private boolean h2ConsolePermit;

    @Value("${educonnect.security.dev-token-enabled:false}")
    private boolean devTokenEnabled;

    @Value("${educonnect.cors.allowed-origins:http://localhost:4200}")
    private String allowedOrigins;

    public SecurityConfig(
            KeycloakJwtAuthenticationConverter jwtAuthenticationConverter,
            RestAuthenticationEntryPoint authenticationEntryPoint,
            RestAccessDeniedHandler accessDeniedHandler
    ) {
        this.jwtAuthenticationConverter = jwtAuthenticationConverter;
        this.authenticationEntryPoint = authenticationEntryPoint;
        this.accessDeniedHandler = accessDeniedHandler;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(headers -> {
                    if (h2ConsolePermit) {
                        headers.frameOptions(frame -> frame.sameOrigin());
                    }
                })
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                )
                .authorizeHttpRequests(auth -> {
                    auth.requestMatchers("/actuator/health", "/actuator/health/**", "/actuator/info").permitAll();
                    auth.requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll();
                    auth.requestMatchers(HttpMethod.OPTIONS, "/**").permitAll();

                    if (h2ConsolePermit) {
                        auth.requestMatchers("/h2-console/**").permitAll();
                    }
                    if (devTokenEnabled) {
                        auth.requestMatchers("/api/dev/**").permitAll();
                    }

                    // Statistiques d'examen : personnel uniquement.
                    auth.requestMatchers(HttpMethod.GET, "/api/examens/*/statistiques").hasAnyRole(STAFF);

                    // Consultations accessibles à tout utilisateur authentifié :
                    // les règles fines (classe, propriété du résultat, publication)
                    // sont appliquées dans les services.
                    auth.requestMatchers(HttpMethod.GET, "/api/examens/**").authenticated();
                    auth.requestMatchers(HttpMethod.GET, "/api/resultats/**").authenticated();

                    // Écritures réservées au personnel autorisé.
                    auth.requestMatchers("/api/examens/**").hasAnyRole(STAFF);
                    auth.requestMatchers("/api/resultats/**").hasAnyRole(STAFF);

                    auth.anyRequest().authenticated();
                })
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter))
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                );

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(origine -> !origine.isBlank())
                .toList());
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setExposedHeaders(List.of("Location"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
