package com.peerhour.auth.infrastructure.persistence;

import com.peerhour.auth.infrastructure.persistence.document.GoogleOAuthAuthorizationRequestDocument;
import com.peerhour.auth.infrastructure.persistence.repository.MongoOAuth2AuthorizationRequestRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class MongoOAuth2AuthorizationRequestRepositoryTest {

    @Test
    void savesStateNonceAndPkceDataInTheSharedAuthDatabaseWithShortExpiry() {
        MongoTemplate mongo = mock(MongoTemplate.class);
        Clock clock = Clock.fixed(Instant.parse("2026-01-02T03:04:05Z"), ZoneOffset.UTC);
        var repository = new MongoOAuth2AuthorizationRequestRepository(mongo, clock);
        OAuth2AuthorizationRequest authorizationRequest = authorizationRequest();

        repository.saveAuthorizationRequest(authorizationRequest, new MockHttpServletRequest(), new MockHttpServletResponse());

        verify(mongo).save(argThat(document -> document instanceof GoogleOAuthAuthorizationRequestDocument stored
                && stored.id().equals("single-use-state")
                && stored.state().equals("single-use-state")
                && stored.attributes().get("nonce").equals("generated-nonce")
                && stored.attributes().get("code_verifier").equals("pkce-verifier")
                && stored.expiresAt().equals(clock.instant().plusSeconds(300))));
    }

    @Test
    void consumesStateAtomicallyAndRejectsAReplay() {
        MongoTemplate mongo = mock(MongoTemplate.class);
        Clock clock = Clock.fixed(Instant.parse("2026-01-02T03:04:05Z"), ZoneOffset.UTC);
        var repository = new MongoOAuth2AuthorizationRequestRepository(mongo, clock);
        OAuth2AuthorizationRequest original = authorizationRequest();
        GoogleOAuthAuthorizationRequestDocument stored = new GoogleOAuthAuthorizationRequestDocument(
                original.getState(), original.getState(), original.getAuthorizationUri(), original.getClientId(),
                original.getRedirectUri(), original.getScopes(), original.getAttributes(), original.getAdditionalParameters(),
                clock.instant().plusSeconds(300));
        when(mongo.findAndRemove(any(Query.class), eq(GoogleOAuthAuthorizationRequestDocument.class)))
                .thenReturn(stored)
                .thenReturn((GoogleOAuthAuthorizationRequestDocument) null);
        MockHttpServletRequest callback = new MockHttpServletRequest();
        callback.setParameter("state", original.getState());

        OAuth2AuthorizationRequest consumed = repository.removeAuthorizationRequest(callback, new MockHttpServletResponse());
        OAuth2AuthorizationRequest replayed = repository.removeAuthorizationRequest(callback, new MockHttpServletResponse());

        assertNotNull(consumed);
        assertEquals(original.getState(), consumed.getState());
        assertEquals("pkce-verifier", consumed.getAttribute("code_verifier"));
        assertNull(replayed);
        verify(mongo, times(2)).findAndRemove(any(Query.class), eq(GoogleOAuthAuthorizationRequestDocument.class));
    }

    @Test
    void callbackWithMismatchedStateCannotLoadOrConsumeAnotherAuthorizationRequest() {
        MongoTemplate mongo = mock(MongoTemplate.class);
        Clock clock = Clock.fixed(Instant.parse("2026-01-02T03:04:05Z"), ZoneOffset.UTC);
        var repository = new MongoOAuth2AuthorizationRequestRepository(mongo, clock);
        MockHttpServletRequest callback = new MockHttpServletRequest();
        callback.setParameter("state", "attacker-supplied-state");
        when(mongo.findById("attacker-supplied-state", GoogleOAuthAuthorizationRequestDocument.class))
                .thenReturn(null);
        when(mongo.findAndRemove(any(Query.class), eq(GoogleOAuthAuthorizationRequestDocument.class)))
                .thenReturn(null);

        assertNull(repository.loadAuthorizationRequest(callback));
        assertNull(repository.removeAuthorizationRequest(callback, new MockHttpServletResponse()));
    }

    private static OAuth2AuthorizationRequest authorizationRequest() {
        return OAuth2AuthorizationRequest.authorizationCode()
                .authorizationUri("https://accounts.google.com/o/oauth2/v2/auth")
                .clientId("google-client-id")
                .redirectUri("http://localhost:8080/login/oauth2/code/google")
                .scopes(Set.of("openid", "email", "profile"))
                .state("single-use-state")
                .attributes(attributes -> {
                    attributes.put("nonce", "generated-nonce");
                    attributes.put("code_verifier", "pkce-verifier");
                })
                .additionalParameters(parameters -> parameters.put("code_challenge", "challenge"))
                .build();
    }
}
