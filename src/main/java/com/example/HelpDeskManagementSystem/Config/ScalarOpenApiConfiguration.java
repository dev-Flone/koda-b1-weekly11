
package com.example.HelpDeskManagementSystem.config;

import java.util.Set;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ScalarOpenApiConfiguration {

    @Bean
    public OpenApiCustomizer optionalEnumParametersDisabledByDefault() {

        return openApi -> {
            if (openApi.getComponents() == null) {
                openApi.setComponents(new Components());
            }
            openApi.getComponents().addSecuritySchemes(
                    "BearerAuth",
                    new SecurityScheme()
                            .type(SecurityScheme.Type.HTTP)
                            .scheme("bearer")
                            .bearerFormat("JWT"));

            if (openApi.getPaths() != null) {
                openApi.getPaths().forEach((path, pathItem) -> pathItem.readOperations().forEach(operation -> {
                    if (!path.equals("/api/auth/login") && !path.equals("/api/auth/register")) {
                        operation.addSecurityItem(new SecurityRequirement().addList("BearerAuth"));
                    }
                }));
            }

            var ticketSearch = openApi.getPaths().get("/api/tickets");
            if (ticketSearch == null || ticketSearch.getGet() == null) {
                return;
            }

            var operation = ticketSearch.getGet();
            if (operation.getParameters() == null) {
                return;
            }

            operation.getParameters().stream()
                    .filter(parameter -> "query".equals(parameter.getIn()))
                    .filter(parameter -> Set.of("priority", "status")
                            .contains(parameter.getName()))
                    .forEach(parameter -> {
                        if (parameter.getSchema() != null) {
                            parameter.getSchema().setEnum(null);
                        }
                        if ("priority".equals(parameter.getName())) {
                            parameter.setDescription(
                                    "Optional filter. Valid values: LOW, MEDIUM, HIGH, CRITICAL.");
                        } else {
                            parameter.setDescription(
                                    "Optional filter. Valid values: OPEN, IN_PROGRESS, RESOLVED, CLOSED.");
                        }
                    });
        };
    }
}
