package com.peerhour.auth.infrastructure.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PeerHourJwtValidatorTest {

    private final PeerHourJwtValidator validator = new PeerHourJwtValidator();

    @Test
    void acceptsOnlyCurrentAudienceVersionAndRoleClaims() {
        var result = validator.validate(jwt(List.of("USER"), 2, List.of("peerhour-api")));

        assertTrue(result.hasErrors() == false);
    }

    @Test
    void rejectsLegacyModeratorClaimAndOldPolicyVersion() {
        var moderatorToken = validator.validate(jwt(List.of("COMMUNITY_MODERATOR"), 1, List.of("peerhour-api")));
        var oldToken = validator.validate(jwt(List.of("USER"), null, List.of("peerhour-api")));

        assertTrue(moderatorToken.hasErrors());
        assertTrue(oldToken.hasErrors());
    }

    private Jwt jwt(List<String> roles, Integer authorizationVersion, List<String> audience) {
        Instant now = Instant.parse("2026-12-01T00:00:00Z");
        Map<String, Object> headers = Map.of("alg", "RS256");
        Map<String, Object> claims = new java.util.HashMap<>();
        claims.put("iss", "peerhour");
        claims.put("sub", "account-1");
        claims.put("aud", audience);
        claims.put("iat", now);
        claims.put("exp", now.plusSeconds(60));
        claims.put("roles", roles);
        if (authorizationVersion != null) {
            claims.put("authz_version", authorizationVersion);
        }
        return new Jwt("token-value", now, now.plusSeconds(60), headers, claims);
    }
}
