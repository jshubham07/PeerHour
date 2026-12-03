package com.peerhour.auth.infrastructure.security;

import com.peerhour.auth.application.port.out.AdminBootstrapCredentialPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class ConfiguredAdminBootstrapCredentialAdapter implements AdminBootstrapCredentialPort {

    private static final int MINIMUM_TOKEN_LENGTH = 43;
    private final String configuredToken;

    public ConfiguredAdminBootstrapCredentialAdapter(
            @Value("${peerhour.security.admin-bootstrap-token:}") String configuredToken) {
        this.configuredToken = configuredToken;
    }

    @Override
    public boolean isConfigured() {
        return configuredToken.length() >= MINIMUM_TOKEN_LENGTH;
    }

    @Override
    public boolean matches(String suppliedToken) {
        if (!isConfigured() || suppliedToken == null || suppliedToken.isBlank()) {
            return false;
        }
        return MessageDigest.isEqual(
                configuredToken.getBytes(StandardCharsets.UTF_8),
                suppliedToken.getBytes(StandardCharsets.UTF_8));
    }
}
