package com.peerhour.auth.infrastructure.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfiguredAdminBootstrapCredentialAdapterTest {

    @Test
    void requiresAtLeast256BitsWorthOfBase64TokenAndMatchesIt() {
        String configured = "A".repeat(43);
        var adapter = new ConfiguredAdminBootstrapCredentialAdapter(configured);

        assertTrue(adapter.isConfigured());
        assertTrue(adapter.matches(configured));
        assertFalse(adapter.matches(configured + "different"));
    }

    @Test
    void rejectsMissingOrShortConfiguration() {
        var adapter = new ConfiguredAdminBootstrapCredentialAdapter("short");

        assertFalse(adapter.isConfigured());
        assertFalse(adapter.matches("short"));
    }
}
