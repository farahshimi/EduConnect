package tn.esprit.internshipservice.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.responses.ApiResponse;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI internshipOpenAPI() {

        return new OpenAPI()

                .addServersItem(new Server()
                        .url("/internship-service")
                        .description("API Gateway"))

                .info(new Info()
                        .title("EduConnect - Internship Service")
                        .description(
                                "API de gestion des offres de stage " +
                                        "et des candidatures, sécurisée par Keycloak."
                        )
                        .version("1.0.0"))

                .components(new Components()
                        .addSecuritySchemes(
                                "bearerAuth",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                        ))

                .addSecurityItem(
                        new SecurityRequirement().addList("bearerAuth")
                );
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