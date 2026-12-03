package com.peerhour.auth.application.service;

import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Component
public class RoleMigrationPolicy {

    private static final Set<String> LEGACY_USER_ROLES = Set.of(
            "MEMBER", "ROLE_MEMBER", "COMMUNITY_MODERATOR", "ROLE_COMMUNITY_MODERATOR");

    public MigrationResult migrate(Collection<String> storedRoles) {
        List<String> roles = storedRoles == null ? List.of() : storedRoles.stream()
                .filter(java.util.Objects::nonNull)
                .map(role -> role.trim().toUpperCase(Locale.ROOT))
                .toList();
        boolean wasModerator = roles.stream().anyMatch(role ->
                role.equals("COMMUNITY_MODERATOR") || role.equals("ROLE_COMMUNITY_MODERATOR"));
        boolean wasAdmin = roles.stream().anyMatch(role -> role.equals("ADMIN") || role.equals("ROLE_ADMIN"));
        List<String> migratedRoles = List.of(wasAdmin ? "ADMIN" : "USER");
        return new MigrationResult(migratedRoles, wasModerator, !migratedRoles.equals(roles));
    }

    public record MigrationResult(List<String> roles, boolean wasModerator, boolean changed) {
    }
}
