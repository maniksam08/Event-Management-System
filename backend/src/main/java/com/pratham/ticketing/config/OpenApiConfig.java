package com.pratham.ticketing.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.Map;
import java.util.TreeSet;

/**
 * The OpenAPI contract (served at /v3/api-docs, browsable at /swagger-ui.html). The frontend's TypeScript
 * types are generated from it, so it must say exactly which fields are always present.
 */
@Configuration
public class OpenApiConfig {

    private static final String BEARER = "bearerAuth";

    @Bean
    OpenAPI ticketingApi() {
        return new OpenAPI()
                .info(new Info().title("Event Ticket Booking API").version("1.0")
                        .description("Register, browse and search events, book and cancel tickets; admins manage events."))
                .components(new Components().addSecuritySchemes(BEARER,
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }

    /**
     * Every property is always present unless it is marked nullable (e.g. a booking's cancelledAt).
     * Without this, generated clients would treat every field as optional.
     */
    @Bean
    OpenApiCustomizer everyNonNullablePropertyIsRequired() {
        return openApi -> openApi.getComponents().getSchemas().values().forEach(schema -> {
            Map<String, Schema> properties = schema.getProperties();
            if (properties == null) {
                return;
            }
            TreeSet<String> required = new TreeSet<>();
            properties.forEach((name, property) -> {
                if (!Boolean.TRUE.equals(property.getNullable())) {
                    required.add(name);
                }
            });
            schema.setRequired(new ArrayList<>(required));
        });
    }
}
