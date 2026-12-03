package com.peerhour.auth.infrastructure.security;

import com.peerhour.auth.domain.model.MemberAccount;
import com.peerhour.auth.domain.enums.Role;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import java.security.KeyPairGenerator;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class JwtAccessTokenIssuerTest {

    @Test
    void issuesVerifiablePeerHourJwtWithExpectedAudienceAndGoogleMemberRole() throws Exception {
        Instant now = Instant.now().minusSeconds(5).truncatedTo(java.time.temporal.ChronoUnit.SECONDS);
        var keyPairGenerator = KeyPairGenerator.getInstance("RSA");
        keyPairGenerator.initialize(2048);
        var keyPair = keyPairGenerator.generateKeyPair();
        var keys = new JwtKeyConfiguration.RsaSigningKeys(
                (java.security.interfaces.RSAPrivateKey) keyPair.getPrivate(),
                (java.security.interfaces.RSAPublicKey) keyPair.getPublic(), "test-signing-key");
        JwtKeyConfiguration jwtConfiguration = new JwtKeyConfiguration();
        var encoder = jwtConfiguration.jwtEncoder(keys);
        var decoder = jwtConfiguration.jwtDecoder(keys, "peerhour");
        JwtAccessTokenIssuer issuer = new JwtAccessTokenIssuer(
                encoder, keys, Clock.fixed(now, ZoneOffset.UTC), "peerhour", Duration.ofMinutes(5));
        MemberAccount member = MemberAccount.activeGoogleUser(
                "google-member-1", "member@example.com", "Google Member", "random-hash", "google-sub", now);

        var issued = issuer.issue(member);
        Jwt decoded = decoder.decode(issued.value());

        assertFalse(issued.value().isBlank());
        assertEquals("peerhour", decoded.getClaimAsString("iss"));
        assertEquals("google-member-1", decoded.getSubject());
        assertEquals(java.util.List.of("peerhour-api"), decoded.getAudience());
        assertEquals(Set.of("USER"), Set.copyOf(decoded.getClaimAsStringList("roles")));
        assertEquals("member@example.com", decoded.getClaimAsString("email"));
        assertEquals(now.plus(Duration.ofMinutes(5)), decoded.getExpiresAt());
        assertEquals(decoded.getExpiresAt(), issued.expiresAt());
    }
}
