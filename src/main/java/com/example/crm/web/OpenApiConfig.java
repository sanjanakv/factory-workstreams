package com.example.crm.web;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI crmOpenApi() {
        return new OpenAPI().info(new Info()
                .title("CRM API")
                .version("v1")
                .description("In-memory CRM: companies, contacts, deals, notes and the pipeline report. "
                        + "Errors are RFC 7807 ProblemDetail; validation errors carry an \"errors\" field-to-message map."));
    }
}
