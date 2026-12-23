package io.github.soulflys02.springbank.customer;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;

import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;

class KeycloakUsersTests {
    private MockRestServiceServer keycloak;
    private KeycloakUsers keycloakUsers;

    @BeforeEach
    void createKeycloakUsers() {
        ClientRegistration registration = ClientRegistration.withRegistrationId("keycloak")
                .clientId("spring-bank-back")
                .authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
                .tokenUri("http://keycloak/token")
                .build();
        OAuth2AccessToken token = new OAuth2AccessToken(
                OAuth2AccessToken.TokenType.BEARER,
                "back-token",
                Instant.now(),
                Instant.now().plusSeconds(300));
        OAuth2AuthorizedClientService clientService = mock();
        when(clientService.loadAuthorizedClient(eq("keycloak"), any()))
                .thenReturn(new OAuth2AuthorizedClient(registration, "spring-bank-back", token));

        RestClient.Builder builder = RestClient.builder();
        keycloak = MockRestServiceServer.bindTo(builder).build();
        keycloakUsers = new KeycloakUsers(
                builder,
                new InMemoryClientRegistrationRepository(registration),
                clientService,
                "http://keycloak/admin");
    }

    @Test
    void acceptsAUserWhoIsAlreadyDeleted() {
        keycloak.expect(requestTo("http://keycloak/admin/users/ada"))
                .andExpect(method(HttpMethod.DELETE))
                .andExpect(header("Authorization", "Bearer back-token"))
                .andRespond(withResourceNotFound());

        keycloakUsers.delete("ada");

        keycloak.verify();
    }

    @Test
    void failsWhenKeycloakFails() {
        keycloak.expect(requestTo("http://keycloak/admin/users/ada")).andRespond(withServerError());

        assertThatThrownBy(() -> keycloakUsers.delete("ada")).isInstanceOf(HttpServerErrorException.class);
    }
}
