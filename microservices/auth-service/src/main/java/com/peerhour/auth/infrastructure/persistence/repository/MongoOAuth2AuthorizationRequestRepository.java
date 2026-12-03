package com.peerhour.auth.infrastructure.persistence.repository;

import com.peerhour.auth.infrastructure.persistence.document.GoogleOAuthAuthorizationRequestDocument;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.security.oauth2.client.web.AuthorizationRequestRepository;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.stereotype.Component;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.time.Clock;
import java.time.Duration;
import java.util.HashMap;

@Component
public final class MongoOAuth2AuthorizationRequestRepository implements AuthorizationRequestRepository<OAuth2AuthorizationRequest> {
    private static final Duration REQUEST_LIFETIME = Duration.ofMinutes(5);

    private final MongoTemplate mongo;
    private final Clock clock;

    public MongoOAuth2AuthorizationRequestRepository(MongoTemplate mongo, Clock clock) {
        this.mongo = mongo;
        this.clock = clock;
    }

    @Override
    public OAuth2AuthorizationRequest loadAuthorizationRequest(HttpServletRequest request) {
        String state = request.getParameter("state");
        if (state == null || state.isBlank()) return null;
        GoogleOAuthAuthorizationRequestDocument document = mongo.findById(state, GoogleOAuthAuthorizationRequestDocument.class);
        if (document == null || !document.expiresAt().isAfter(clock.instant())) return null;
        return toAuthorizationRequest(document);
    }

    @Override
    public void saveAuthorizationRequest(OAuth2AuthorizationRequest authorizationRequest,
                                         HttpServletRequest request, HttpServletResponse response) {
        if (authorizationRequest == null) {
            String state = request.getParameter("state");
            if (state != null) remove(state);
            return;
        }
        if (authorizationRequest.getState() == null || authorizationRequest.getState().isBlank()) {
            throw new IllegalArgumentException("OAuth authorization request has no state.");
        }
        var document = new GoogleOAuthAuthorizationRequestDocument(
                authorizationRequest.getState(), authorizationRequest.getState(), authorizationRequest.getAuthorizationUri(),
                authorizationRequest.getClientId(), authorizationRequest.getRedirectUri(), authorizationRequest.getScopes(),
                new HashMap<>(authorizationRequest.getAttributes()), new HashMap<>(authorizationRequest.getAdditionalParameters()),
                clock.instant().plus(REQUEST_LIFETIME));
        mongo.save(document);
    }

    @Override
    public OAuth2AuthorizationRequest removeAuthorizationRequest(HttpServletRequest request, HttpServletResponse response) {
        String state = request.getParameter("state");
        if (state == null || state.isBlank()) return null;
        Query query = Query.query(Criteria.where("_id").is(state).and("expiresAt").gt(clock.instant()));
        GoogleOAuthAuthorizationRequestDocument document = mongo.findAndRemove(query, GoogleOAuthAuthorizationRequestDocument.class);
        if (document == null || !document.state().equals(state)) return null;
        return toAuthorizationRequest(document);
    }

    private void remove(String state) {
        mongo.remove(Query.query(Criteria.where("_id").is(state)), GoogleOAuthAuthorizationRequestDocument.class);
    }

    private OAuth2AuthorizationRequest toAuthorizationRequest(GoogleOAuthAuthorizationRequestDocument document) {
        return OAuth2AuthorizationRequest.authorizationCode()
                .authorizationUri(document.authorizationUri())
                .clientId(document.clientId())
                .redirectUri(document.redirectUri())
                .scopes(document.scopes())
                .state(document.state())
                .attributes(attributes -> attributes.putAll(document.attributes()))
                .additionalParameters(parameters -> parameters.putAll(document.additionalParameters()))
                .build();
    }
}
