package com.peerhour.auth.infrastructure.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class GoogleAuthorizationRequestResolverTest {

    @Test
    void requestsOnlyRequiredScopesAndAddsStateNonceAndPkce() {
        OAuth2AuthorizationRequest authorizationRequest = resolver().resolve(request(false));

        assertNotNull(authorizationRequest);
        assertEquals(Set.of("openid", "email", "profile"), authorizationRequest.getScopes());
        assertNotNull(authorizationRequest.getState());
        assertNotNull(authorizationRequest.getAttribute("nonce"));
        assertNotNull(authorizationRequest.getAttribute("code_verifier"));
        assertEquals("S256", authorizationRequest.getAdditionalParameters().get("code_challenge_method"));
        assertNotNull(authorizationRequest.getAdditionalParameters().get("code_challenge"));
    }

    @Test
    void obsoleteLinkQueryDoesNotAttachPeerHourAccountDataOrChangeGoogleLogin() {
        OAuth2AuthorizationRequest authorizationRequest = resolver().resolve(request(true));

        assertNotNull(authorizationRequest);
        assertEquals(Set.of("openid", "email", "profile"), authorizationRequest.getScopes());
        assertNotNull(authorizationRequest.getState());
        assertNotNull(authorizationRequest.getAttribute("nonce"));
        assertNotNull(authorizationRequest.getAttribute("code_verifier"));
        assertFalse(authorizationRequest.getAttributes().containsKey("peerhour.google.link_account_id"));
        assertFalse(authorizationRequest.getAttributes().containsKey("accountId"));
    }

    private static OAuth2AuthorizationRequestResolver resolver() {
        ClientRegistration registration = ClientRegistration.withRegistrationId("google")
                .clientId("google-client-id")
                .clientSecret("unused-test-secret")
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("http://localhost:8080/login/oauth2/code/google")
                .scope("openid", "email", "profile")
                .authorizationUri("https://accounts.google.com/o/oauth2/v2/auth")
                .tokenUri("https://oauth2.googleapis.com/token")
                .jwkSetUri("https://www.googleapis.com/oauth2/v3/certs")
                .userInfoUri("https://openidconnect.googleapis.com/v1/userinfo")
                .userNameAttributeName("sub")
                .issuerUri("https://accounts.google.com")
                .clientSettings(ClientRegistration.ClientSettings.builder().requireProofKey(true).build())
                .clientName("Google")
                .build();
        return new DefaultOAuth2AuthorizationRequestResolver(
                new InMemoryClientRegistrationRepository(registration), "/oauth2/authorization");
    }

    private static MockHttpServletRequest request(boolean obsoleteLinkQuery) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/oauth2/authorization/google");
        request.setServletPath("/oauth2/authorization/google");
        if (obsoleteLinkQuery) {
            request.setParameter("link", "true");
            request.setParameter("accountId", "untrusted-frontend-account-id");
        }
        return request;
    }
}
