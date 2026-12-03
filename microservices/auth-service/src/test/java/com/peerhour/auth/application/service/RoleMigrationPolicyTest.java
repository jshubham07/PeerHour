package com.peerhour.auth.application.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoleMigrationPolicyTest {

    private final RoleMigrationPolicy policy = new RoleMigrationPolicy();

    @Test
    void formerModeratorBecomesUserAndIsFlaggedForRefreshSessionRevocation() {
        var result = policy.migrate(List.of("COMMUNITY_MODERATOR"));

        assertEquals(List.of("USER"), result.roles());
        assertTrue(result.wasModerator());
        assertTrue(result.changed());
    }

    @Test
    void existingAdministratorIsPreservedAndFormerModeratorIsNotPromoted() {
        var moderator = policy.migrate(List.of("COMMUNITY_MODERATOR"));
        var administrator = policy.migrate(List.of("ADMIN"));

        assertEquals(List.of("USER"), moderator.roles());
        assertEquals(List.of("ADMIN"), administrator.roles());
        assertFalse(administrator.wasModerator());
    }

    @Test
    void alreadyMigratedUserIsIdempotent() {
        var result = policy.migrate(List.of("USER"));

        assertEquals(List.of("USER"), result.roles());
        assertFalse(result.changed());
    }
}
