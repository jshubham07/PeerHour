package com.peerhour.auth.infrastructure.security;

import com.peerhour.auth.application.port.out.AccessTokenIssuerPort;
import com.peerhour.auth.domain.model.MemberAccount;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Component
public class JwtAccessTokenIssuer implements AccessTokenIssuerPort {

    private final JwtEncoder encoder;
    private final JwtKeyConfiguration.RsaSigningKeys keys;
    private final Clock clock;
    private final String issuer;
    private final Duration accessLifetime;

    public JwtAccessTokenIssuer(
            JwtEncoder encoder,
            JwtKeyConfiguration.RsaSigningKeys keys,
            Clock clock,
            @Value("${peerhour.security.jwt.issuer:peerhour}") String issuer,
            @Value("${peerhour.security.jwt.access-lifetime:PT5M}") Duration accessLifetime) {
        this.encoder = encoder;
        this.keys = keys;
        this.clock = clock;
        this.issuer = issuer;
        this.accessLifetime = accessLifetime;
    }

    @Override
    public IssuedAccessToken issue(MemberAccount account) {
        Instant issuedAt = clock.instant();
        Instant expiresAt = issuedAt.plus(accessLifetime);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject(account.id())
                .audience(java.util.List.of("peerhour-api"))
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .id(UUID.randomUUID().toString())
                .claim("email", account.email())
                .claim("name", account.displayName())
                .claim("authz_version", 2)
                .claim("roles", account.roles().stream().map(Enum::name).sorted().toList())
                .build();
        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).keyId(keys.keyId()).build();
        return new IssuedAccessToken(encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue(), expiresAt);
    }
}
