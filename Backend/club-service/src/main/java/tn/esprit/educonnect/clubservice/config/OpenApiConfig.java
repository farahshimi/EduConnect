package tn.esprit.educonnect.clubservice.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.OAuthFlows;
import io.swagger.v3.oas.models.security.Scopes;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI(
            @Value("${educonnect.openapi.title:club-service}") String title,
            @Value("${KEYCLOAK_ISSUER_URI:http://localhost:8180/realms/educonnect}") String issuer) {
        String oidc = issuer + "/protocol/openid-connect";
        OAuthFlow code = new OAuthFlow()
                .authorizationUrl(oidc + "/auth")
                .tokenUrl(oidc + "/token")
                .scopes(new Scopes().addString("openid", "Connexion avec Keycloak"));
        return new OpenAPI()
                .info(new Info().title(title).version("1.0.0"))
                .addServersItem(new Server().url("/club-service").description("Gateway"))
                .components(new Components()
                        .addSecuritySchemes("keycloak", new SecurityScheme()
                                .type(SecurityScheme.Type.OAUTH2)
                                .description("Connexion Keycloak avec PKCE. Laissez le secret vide.")
                                .flows(new OAuthFlows().authorizationCode(code)))
                        .addSecuritySchemes("bearerAuth", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .description("Option manuelle. Collez le JWT sans le préfixe Bearer.")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("keycloak", "openid"))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }

    @Bean
    public org.springdoc.core.customizers.OpenApiCustomizer publicOperations() {
        return api -> {
            for (String path : java.util.List.of("/api/clubs", "/api/clubs/{id}", "/api/clubs/categorie/{categorie}")) {
                var item = api.getPaths().get(path);
                if (item != null && item.getGet() != null) {
                    item.getGet().setSecurity(java.util.List.of());
                }
            }
        };
    }
}
