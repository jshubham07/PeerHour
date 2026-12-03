package com.peerhour.auth.infrastructure.security;

import org.springframework.security.oauth2.client.oidc.authentication.OidcIdTokenDecoderFactory;
import org.springframework.security.oauth2.client.oidc.authentication.OidcIdTokenValidator;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtDecoderFactory;
import org.springframework.security.oauth2.jwt.JwtValidators;

import java.util.HashMap;
import java.util.Map;

public final class GoogleIdTokenDecoderFactory implements JwtDecoderFactory<ClientRegistration> {
    public static final String CANONICAL_ISSUER = "https://accounts.google.com";
    private static final String LEGACY_ISSUER = "accounts.google.com";

    private final OidcIdTokenDecoderFactory delegate = new OidcIdTokenDecoderFactory();

    public GoogleIdTokenDecoderFactory() {
        delegate.setJwtValidatorFactory(GoogleIdTokenDecoderFactory::googleValidators);
    }

    @Override
    public JwtDecoder createDecoder(ClientRegistration clientRegistration) {
        return delegate.createDecoder(clientRegistration);
    }

    static Jwt normalizeGoogleIssuer(Jwt token) {
        if (!LEGACY_ISSUER.equals(String.valueOf(token.getClaims().get("iss")))) return token;
        Map<String, Object> normalizedClaims = new HashMap<>(token.getClaims());
        normalizedClaims.put("iss", CANONICAL_ISSUER);
        return new Jwt(token.getTokenValue(), token.getIssuedAt(), token.getExpiresAt(),
                token.getHeaders(), normalizedClaims);
    }

    static OAuth2TokenValidator<Jwt> googleValidators(ClientRegistration registration) {
        OAuth2TokenValidator<Jwt> standardValidators =
                JwtValidators.createDefaultWithValidators(new OidcIdTokenValidator(registration));
        return token -> standardValidators.validate(normalizeGoogleIssuer(token));
    }
}
