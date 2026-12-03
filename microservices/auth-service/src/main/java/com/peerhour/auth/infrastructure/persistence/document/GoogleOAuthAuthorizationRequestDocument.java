package com.peerhour.auth.infrastructure.persistence.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.Map;
import java.util.Set;

@Document("google_oauth_authorization_requests")
public record GoogleOAuthAuthorizationRequestDocument(
        @Id String id,
        String state,
        String authorizationUri,
        String clientId,
        String redirectUri,
        Set<String> scopes,
        Map<String, Object> attributes,
        Map<String, Object> additionalParameters,
        @Indexed(expireAfter = "0s") Instant expiresAt) {
}
