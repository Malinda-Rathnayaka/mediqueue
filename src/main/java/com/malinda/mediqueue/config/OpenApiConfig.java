package com.malinda.mediqueue.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configures OpenAPI 3.0 / Swagger UI documentation with JWT Bearer authentication support.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI mediQueueOpenAPI() {
        final String securitySchemeName = "bearerAuth";
        return new OpenAPI()
                .info(new Info()
                        .title("MediQueue Hospital Token & Queue Management API")
                        .description("Production-grade REST API featuring JWT RBAC, Optimistic Locking, and Redis Live Queue Caching.")
                        .version("v1.0.0")
                        .contact(new Contact()
                                .name("Malinda Rathnayaka")
                                .url("https://github.com/Malinda-Rathnayaka/mediqueue")))
                .addSecurityItem(new SecurityRequirement().addList(securitySchemeName))
                .components(new Components()
                        .addSecuritySchemes(securitySchemeName,
                                new SecurityScheme()
                                        .name(securitySchemeName)
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")));
    }
}