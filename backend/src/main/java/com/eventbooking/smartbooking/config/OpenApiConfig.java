package com.eventbooking.smartbooking.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configures interactive Swagger UI documentation with Bearer JWT support.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI smartBookingOpenApi() {
        String securitySchemeName = "bearerAuth";
        return new OpenAPI()
            .info(new Info()
                .title("Smart Event Booking & Seat Reservation API")
                .version("1.0.0")
                .description("REST API for event discovery, atomic seat locking, simulated checkout, and admin management."))
            .addSecurityItem(new SecurityRequirement().addList(securitySchemeName))
            .components(new Components().addSecuritySchemes(
                securitySchemeName,
                new SecurityScheme()
                    .name(securitySchemeName)
                    .type(SecurityScheme.Type.HTTP)
                    .scheme("bearer")
                    .bearerFormat("JWT")
            ));
    }
}
