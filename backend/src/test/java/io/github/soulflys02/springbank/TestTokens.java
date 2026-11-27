package io.github.soulflys02.springbank;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;

public final class TestTokens {
    private TestTokens() {
    }

    public static JwtRequestPostProcessor client(String keycloakId) {
        return client(keycloakId, "Test", "Client");
    }

    public static JwtRequestPostProcessor client(String keycloakId, String firstName, String lastName) {
        return jwt()
                .jwt(token -> token
                        .subject(keycloakId)
                        .claim("given_name", firstName)
                        .claim("family_name", lastName)
                        .claim("email", "%s.%s@spring-bank.test".formatted(firstName, lastName)))
                .authorities(new SimpleGrantedAuthority("ROLE_client"));
    }
}
