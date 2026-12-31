package lk.apiguard.clinic.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * In the OpenAPI file, every endpoint needs login unless it says that it does not.
 * This only describes the API. The real lock is in SecurityConfig.
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Clinic API",
                version = "1.0",
                description = "A practice API with made-up data. Never put real data in it."),
        security = @SecurityRequirement(name = "bearerAuth"))
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT")
public class OpenApiConfig {
}
