package com.peerhour.auth.infrastructure.security;

import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Set;

public class PeerHourJwtValidator implements OAuth2TokenValidator<Jwt> {

    private static final Set<String> ALLOWED_ROLES = Set.of("USER", "ADMIN");
    private static final OAuth2Error INVALID_POLICY = new OAuth2Error(
            "invalid_token", "The token does not match the current PeerHour authorization policy.", null);

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        Object authorizationVersion = jwt.getClaims().get("authz_version");
        List<String> roles = jwt.getClaimAsStringList("roles");
        boolean currentVersion = authorizationVersion instanceof Number number && number.intValue() == 2;
        boolean currentAudience = jwt.getAudience().contains("peerhour-api");
        boolean validRoles = roles != null && !roles.isEmpty() && roles.stream().allMatch(ALLOWED_ROLES::contains);
        return currentVersion && currentAudience && validRoles
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(INVALID_POLICY);
    }
}
