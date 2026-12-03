package com.peerhour.auth.infrastructure.security;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.proc.SecurityContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;

import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.UUID;

@Configuration
public class JwtKeyConfiguration {

    @Bean
    RsaSigningKeys rsaSigningKeys(
            @Value("${peerhour.security.jwt.private-key-path}") String privateKeyPath,
            @Value("${peerhour.security.jwt.public-key-path}") String publicKeyPath) {
        return new RsaSigningKeys(
                RsaKeyLoader.privateKey(Path.of(privateKeyPath)),
                RsaKeyLoader.publicKey(Path.of(publicKeyPath)),
                UUID.randomUUID().toString());
    }

    @Bean
    JwtEncoder jwtEncoder(RsaSigningKeys keys) {
        RSAKey jwk = new RSAKey.Builder(keys.publicKey())
                .privateKey(keys.privateKey())
                .keyID(keys.keyId())
                .build();
        return new NimbusJwtEncoder(new ImmutableJWKSet<SecurityContext>(new JWKSet(jwk)));
    }

    @Bean
    JwtDecoder jwtDecoder(
            RsaSigningKeys keys,
            @Value("${peerhour.security.jwt.issuer:peerhour}") String issuer) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey(keys.publicKey()).build();
        OAuth2TokenValidator<Jwt> validators = new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(issuer),
                new PeerHourJwtValidator());
        decoder.setJwtValidator(validators);
        return decoder;
    }

    @Bean
    SecureRandom secureRandom() {
        return new SecureRandom();
    }

    @Bean
    Clock systemClock() {
        return Clock.systemUTC();
    }

    record RsaSigningKeys(
            java.security.interfaces.RSAPrivateKey privateKey,
            java.security.interfaces.RSAPublicKey publicKey,
            String keyId) {
    }
}
