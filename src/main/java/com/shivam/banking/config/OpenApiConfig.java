package com.shivam.banking.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
    info = @Info(
        title       = "Banking & Finance API",
        version     = "1.0.0",
        description = "Production-grade REST API for banking operations including accounts, transactions, and authentication.",
        contact     = @Contact(name = "Shivam", url = "https://github.com/29shivam")
    ),
    servers = {
        @Server(url = "/api/v1", description = "Default Server")
    }
)
@SecurityScheme(
    name        = "bearerAuth",
    description = "JWT Bearer token authentication",
    scheme      = "bearer",
    type        = SecuritySchemeType.HTTP,
    bearerFormat = "JWT",
    in          = SecuritySchemeIn.HEADER
)
public class OpenApiConfig {
}
