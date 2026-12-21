package io.github.soulflys02.springbank.customer;

import static org.springframework.security.oauth2.client.web.client.RequestAttributeClientRegistrationIdResolver.clientRegistrationId;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.client.OAuth2ClientHttpRequestInterceptor;
import org.springframework.security.oauth2.client.web.client.RequestAttributePrincipalResolver;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Users of the Keycloak realm, managed through the Admin REST API with the token of the {@code spring-bank-back}
 * service account.
 */
@Component
public class KeycloakUsers {
    private final RestClient restClient;

    KeycloakUsers(
            RestClient.Builder restClientBuilder,
            ClientRegistrationRepository clientRegistrationRepository,
            OAuth2AuthorizedClientService authorizedClientService,
            @Value("${spring-bank.keycloak.admin-url}") String adminUrl) {
        OAuth2ClientHttpRequestInterceptor interceptor =
                new OAuth2ClientHttpRequestInterceptor(new AuthorizedClientServiceOAuth2AuthorizedClientManager(
                        clientRegistrationRepository, authorizedClientService));
        // The token belongs to the back itself, not to the customer whose request is being handled
        interceptor.setPrincipalResolver(new RequestAttributePrincipalResolver());
        this.restClient = restClientBuilder
                .baseUrl(adminUrl)
                .requestInterceptor(interceptor)
                .build();
    }

    /**
     * Deletes the user. A user who no longer exists counts as deleted, so that a closure can be retried.
     *
     * @throws org.springframework.web.client.RestClientException if Keycloak cannot be reached or refuses the deletion
     */
    public void delete(String keycloakId) {
        restClient
                .delete()
                .uri("/users/{id}", keycloakId)
                .attributes(clientRegistrationId("keycloak"))
                .retrieve()
                .onStatus(status -> status.isSameCodeAs(HttpStatus.NOT_FOUND), (request, response) -> {})
                .toBodilessEntity();
    }
}
