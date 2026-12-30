package tn.esprit.apigateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @org.springframework.beans.factory.annotation.Value("${metrics.key:}")
    private String metricsKey;

    @org.springframework.beans.factory.annotation.Value("${CORS_ALLOWED_ORIGINS:http://localhost:4200,http://localhost:5173}")
    private List<String> allowedOrigins;

    private boolean collecteAutorisee(String header) {
        return !metricsKey.isBlank() && header != null && java.security.MessageDigest.isEqual(
                ("Scrape " + metricsKey.strip()).getBytes(java.nio.charset.StandardCharsets.UTF_8),
                header.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(
            ServerHttpSecurity http) {

        return http

                .csrf(ServerHttpSecurity.CsrfSpec::disable)

                .cors(cors -> cors.configurationSource(
                        corsConfigurationSource()))

                .securityContextRepository(
                        NoOpServerSecurityContextRepository.getInstance())

                .authorizeExchange(auth -> auth
                        .pathMatchers("/actuator/prometheus", "/actuator/prometheus/**")
                        .access((principal, ctx) -> reactor.core.publisher.Mono.just(
                                new org.springframework.security.authorization.AuthorizationDecision(
                                        collecteAutorisee(ctx.getExchange().getRequest().getHeaders().getFirst("Authorization")))))

                        .pathMatchers(HttpMethod.OPTIONS, "/**")
                        .permitAll()

                        .pathMatchers(
                                "/actuator/health",
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/webjars/**",
                                "/v3/api-docs/**",
                                "/student-service/v3/api-docs/**",
                                "/exam-service/v3/api-docs/**",
                                "/internship-service/v3/api-docs/**",
                                "/club-service/v3/api-docs/**",
                                "/analytics-service/openapi.json",
                                "/analytics-service/health",
                                "/internship-service/api/instance",
                                "/fallback/internship"
                        ).permitAll()

                        .pathMatchers(
                                HttpMethod.GET,
                                "/club-service/api/clubs/stats",
                                "/club-service/api/clubs/*/adhesions"
                        ).authenticated()

                        .pathMatchers(
                                HttpMethod.GET,
                                "/club-service/api/clubs",
                                "/club-service/api/clubs/*",
                                "/club-service/api/clubs/categorie/**"
                        ).permitAll()

                        .pathMatchers(
                                "/student-service/**",
                                "/club-service/**",
                                "/exam-service/**",
                                "/internship-service/**",
                                "/analytics-service/**"
                        ).authenticated()

                        .anyExchange().denyAll()
                )

                .oauth2ResourceServer(oauth ->
                        oauth.jwt(jwt -> {}))

                .build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration config = new CorsConfiguration();

        config.setAllowedOrigins(allowedOrigins);

        config.setAllowedMethods(List.of(
                "GET", "POST", "PUT", "PATCH",
                "DELETE", "OPTIONS"
        ));

        config.setAllowedHeaders(List.of("*"));

        config.setExposedHeaders(List.of(
                "Location",
                "Content-Disposition"
        ));

        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", config);

        return source;
    }
}