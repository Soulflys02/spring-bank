package io.github.soulflys02.springbank.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.soulflys02.springbank.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
public class OpenApiConfigTests {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void apiDocsShowTitleAndVersion() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Spring Bank API"))
                .andExpect(jsonPath("$.info.version").value("v1"));
    }

    @Test
    void apiDocsDeclareKeycloakLogin() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.keycloak.flows.authorizationCode.authorizationUrl")
                        .value("http://localhost:8081/realms/spring-bank/protocol/openid-connect/auth"));
    }

    @Test
    void problemDetailAllowsExtraMembersAtTopLevel() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.schemas.ProblemDetail.properties.properties")
                        .doesNotExist())
                .andExpect(jsonPath("$.components.schemas.ProblemDetail.additionalProperties")
                        .value(true))
                .andExpect(jsonPath("$.components.schemas.ValidationProblemDetail.properties.properties")
                        .doesNotExist());
    }

    @Test
    void badRequestsDocumentTheInvalidFields() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                                "$.paths['/api/v1/accounts/{id}/transfers'].post.responses['400'].content['application/problem+json'].schema['$ref']")
                        .value("#/components/schemas/ValidationProblemDetail"))
                .andExpect(jsonPath("$.components.schemas.ValidationProblemDetail.properties.errors")
                        .exists());
    }
}
