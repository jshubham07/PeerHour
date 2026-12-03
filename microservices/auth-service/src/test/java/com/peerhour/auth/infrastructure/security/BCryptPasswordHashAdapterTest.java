package com.peerhour.auth.infrastructure.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BCryptPasswordHashAdapterTest {

    @Test
    void hashesAndMatchesWithTheSameBcryptConfiguration() {
        BCryptPasswordHashAdapter passwordHashes = new BCryptPasswordHashAdapter();
        String passwordHash = passwordHashes.hash("test-only-long-passphrase");

        assertNotEquals("test-only-long-passphrase", passwordHash);
        assertTrue(passwordHashes.matches("test-only-long-passphrase", passwordHash));
        assertFalse(passwordHashes.matches("different-test-passphrase", passwordHash));
    }
}
