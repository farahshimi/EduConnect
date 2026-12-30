package tn.esprit.internshipservice.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.OAuthFlows;
import io.swagger.v3.oas.models.security.Scopes;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.responses.ApiResponse;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI internshipOpenAPI(
            @Value("${educonnect.openapi.title:internship-service}") String title,
            @Value("${KEYCLOAK_ISSUER_URI:http://localhost:8180/realms/educonnect}") String issuer) {
        String oidc = issuer + "/protocol/openid-connect";
        OAuthFlow code = new OAuthFlow()
                .authorizationUrl(oidc + "/auth")
                .tokenUrl(oidc + "/token")
                .scopes(new Scopes().addString("openid", "Connexion avec Keycloak"));
        return new OpenAPI()

                .addServersItem(new Server()
                        .url("/internship-service")
                        .description("API Gateway"))

                .info(new Info()
                        .title(title)
                        .description(
                                "API de gestion des offres de stage " +
                                        "et des candidatures, sécurisée par Keycloak."
                        )
                        .version("1.0.0"))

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
    public OpenApiCustomizer internshipErrors() {

        return api -> api.getPaths().forEach((path, item) ->
                item.readOperationsMap().forEach((method, operation) ->
                        documentErrors(path, method, operation)
                )
        );
    }

    private void documentErrors(
            String path,
            PathItem.HttpMethod method,
            Operation operation) {

        addResponse(operation, "503", "Microservice indisponible");

        if (path.equals("/api/instance")) {
            operation.setSecurity(List.of());
            return;
        }

        addResponse(operation, "401", "Jeton absent ou invalide");
        addResponse(operation, "403", "Accès refusé");

        if (path.contains("{")) {
            addResponse(operation, "404", "Ressource introuvable");
        }

        documentValidationErrors(path, method, operation);
    }

    private void documentValidationErrors(
            String path,
            PathItem.HttpMethod method,
            Operation operation) {

        if (path.contains("{")
                || method == PathItem.HttpMethod.POST
                || method == PathItem.HttpMethod.PUT) {

            addResponse(operation, "400", "Requête invalide");
        }

        if (method == PathItem.HttpMethod.POST
                || method == PathItem.HttpMethod.PUT
                || method == PathItem.HttpMethod.DELETE) {

            addResponse(operation, "409", "Conflit métier");
        }
    }

    private void addResponse(
            Operation operation,
            String code,
            String description) {

        operation.getResponses().putIfAbsent(
                code,
                new ApiResponse().description(description)
        );
    }
}