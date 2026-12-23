package io.github.soulflys02.springbank.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.soulflys02.springbank.TestcontainersConfiguration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
public class SecurityConfigTests {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtAuthenticationConverter jwtAuthenticationConverter;

    @Test
    void swaggerUiIsPublic() throws Exception {
        mockMvc.perform(get("/swagger-ui.html"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/swagger-ui/index.html"));
        mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }

    @Test
    void apiDocsArePublic() throws Exception {
        mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }

    @Test
    void apiIsProtected() throws Exception {
        mockMvc.perform(get("/api/v1/accounts")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/accounts")).andExpect(status().isUnauthorized());
    }

    @Test
    void clientCannotAccessBackOffice() throws Exception {
        mockMvc.perform(get("/api/v1/admin/customers")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_client"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void backOfficeCanAccessBackOffice() throws Exception {
        mockMvc.perform(get("/api/v1/admin/customers")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_backoffice"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void readsTheRolesFromTheKeycloakToken() {
        Jwt token = Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .claim("realm_access", Map.of("roles", List.of("client")))
                .build();

        assertThat(jwtAuthenticationConverter.convert(token).getAuthorities())
                .contains(new SimpleGrantedAuthority("ROLE_client"));
    }
}
