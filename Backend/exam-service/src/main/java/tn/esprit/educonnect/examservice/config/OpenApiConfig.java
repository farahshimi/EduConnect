package tn.esprit.educonnect.examservice.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Documentation OpenAPI / Swagger UI du MS3.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI educonnectExamOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("EduConnect - Exam Service (MS3)")
                        .description("""
                                API REST de gestion des examens et des résultats.
                                Sécurité : JWT Keycloak (ROLE_ADMIN, ROLE_ENSEIGNANT, ROLE_ETUDIANT).
                                """)
                        .version("1.0.0")
                        .contact(new Contact().name("EduConnect - Mohamed Saad")))
                .components(new Components()
                        .addSecuritySchemes("bearerAuth", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
