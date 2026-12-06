package io.github.soulflys02.springbank.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.OAuthFlow;
import io.swagger.v3.oas.annotations.security.OAuthFlows;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import io.swagger.v3.oas.models.responses.ApiResponse;
import java.util.stream.Stream;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(title = "Spring Bank API", version = "v1", description = "API of a fictional online bank."),
        security = @SecurityRequirement(name = "keycloak"),
        servers = @Server(url = "/"))
@SecurityScheme(
        name = "keycloak",
        type = SecuritySchemeType.OAUTH2,
        flows =
                @OAuthFlows(
                        authorizationCode =
                                @OAuthFlow(
                                        authorizationUrl =
                                                "${spring.security.oauth2.resourceserver.jwt.issuer-uri}/protocol/openid-connect/auth",
                                        tokenUrl =
                                                "${spring.security.oauth2.resourceserver.jwt.issuer-uri}/protocol/openid-connect/token")))
public class OpenApiConfig {

    @Bean
    OpenApiCustomizer problemDetailSchemas() {
        return openApi -> Stream.of("ProblemDetail", "ValidationProblemDetail")
                .map(openApi.getComponents().getSchemas()::get)
                .forEach(problem -> {
                    problem.getProperties().remove("properties");
                    problem.setAdditionalProperties(true);
                });
    }

    @Bean
    OpenApiCustomizer securityResponses() {
        return openApi -> openApi.getPaths().values().forEach(path -> path.readOperations()
                .forEach(operation -> operation.getResponses()
                        .addApiResponse("401", new ApiResponse().description("Missing or invalid access token"))
                        .addApiResponse("403", new ApiResponse().description("The user lacks the required role"))));
    }
}
