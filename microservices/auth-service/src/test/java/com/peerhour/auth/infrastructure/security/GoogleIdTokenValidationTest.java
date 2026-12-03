package com.peerhour.auth.infrastructure.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GoogleIdTokenValidationTest {
    private static final String ISSUER = "https://accounts.google.com";
    private static final String CLIENT_ID = "peerhour-test-client";
    private static final Instant NOW = Instant.now();
    private final ClientRegistration registration = ClientRegistration.withRegistrationId("google")
            .clientId(CLIENT_ID)
            .clientSecret("unused-test-secret")
            .authorizationGrantType(org.springframework.security.oauth2.core.AuthorizationGrantType.AUTHORIZATION_CODE)
            .redirectUri("http://localhost:8080/login/oauth2/code/google")
            .scope("openid", "email", "profile")
            .authorizationUri("https://accounts.google.com/o/oauth2/v2/auth")
            .tokenUri("https://oauth2.googleapis.com/token")
            .jwkSetUri("https://www.googleapis.com/oauth2/v3/certs")
            .userInfoUri("https://openidconnect.googleapis.com/v1/userinfo")
            .userNameAttributeName("sub")
            .issuerUri(ISSUER)
            .clientName("Google")
            .build();

    @Test
    void acceptsExpectedGoogleIssuerAudienceAndValidTimes() {
        OAuth2TokenValidatorResult result = validator().validate(token(ISSUER, List.of(CLIENT_ID), NOW.plusSeconds(300)));

        assertTrue(result.getErrors().isEmpty());
        assertTrue(validator().validate(token("accounts.google.com", List.of(CLIENT_ID), NOW.plusSeconds(300)))
                .getErrors().isEmpty());
    }

    @Test
    void rejectsWrongIssuerWrongAudienceAndExpiredTokens() {
        assertFalse(validator().validate(token("https://untrusted.example", List.of(CLIENT_ID), NOW.plusSeconds(300)))
                .getErrors().isEmpty());
        assertFalse(validator().validate(token(ISSUER, List.of("another-client"), NOW.plusSeconds(300)))
                .getErrors().isEmpty());
        assertFalse(validator().validate(token(ISSUER, List.of(CLIENT_ID), NOW.minusSeconds(120)))
                .getErrors().isEmpty());
    }

    private OAuth2TokenValidator<Jwt> validator() {
        return GoogleIdTokenDecoderFactory.googleValidators(registration);
    }

    private static Jwt token(String issuer, List<String> audience, Instant expiresAt) {
        Instant issuedAt = expiresAt.isBefore(NOW) ? expiresAt.minusSeconds(300) : NOW.minusSeconds(5);
        return Jwt.withTokenValue("test-id-token")
                .header("alg", "RS256")
                .issuer(issuer)
                .subject("google-subject")
                .audience(audience)
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .claim("nonce", "test-nonce")
                .build();
    }
}
