package com.peerhour.auth.domain.model;

import com.peerhour.auth.domain.enums.AccountStatus;
import com.peerhour.auth.domain.enums.Role;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

public record MemberAccount(
        String id,
        String email,
        String displayName,
        String passwordHash,
        Set<Role> roles,
        AccountStatus status,
        Instant createdAt,
        Instant updatedAt,
        String googleSubject) {

    public MemberAccount(String id, String email, String displayName, String passwordHash, Set<Role> roles,
                         AccountStatus status, Instant createdAt, Instant updatedAt) {
        this(id, email, displayName, passwordHash, roles, status, createdAt, updatedAt, null);
    }

    public MemberAccount {
        Objects.requireNonNull(id, "id is required");
        email = Objects.requireNonNull(email, "email is required").trim().toLowerCase(Locale.ROOT);
        displayName = Objects.requireNonNull(displayName, "displayName is required").trim();
        Objects.requireNonNull(passwordHash, "passwordHash is required");
        roles = Set.copyOf(Objects.requireNonNull(roles, "roles are required"));
        Objects.requireNonNull(status, "status is required");
        Objects.requireNonNull(createdAt, "createdAt is required");
        Objects.requireNonNull(updatedAt, "updatedAt is required");
        if (roles.isEmpty()) {
            throw new IllegalArgumentException("An account must have at least one role.");
        }
    }

    public static MemberAccount pendingUser(
            String id,
            String email,
            String displayName,
            String passwordHash,
            Instant now) {
        return new MemberAccount(
                id,
                email,
                displayName,
                passwordHash,
                Set.of(Role.USER),
                AccountStatus.PENDING_EMAIL_VERIFICATION,
                now,
                now,
                null);
    }

    public static MemberAccount activeGoogleUser(
            String id,
            String email,
            String displayName,
            String passwordHash,
            String googleSubject,
            Instant now) {
        return new MemberAccount(id, email, displayName, passwordHash, Set.of(Role.USER),
                AccountStatus.ACTIVE, now, now, Objects.requireNonNull(googleSubject, "googleSubject is required"));
    }

    public static MemberAccount activeAdministrator(
            String id,
            String email,
            String displayName,
            String passwordHash,
            Instant now) {
        return new MemberAccount(
                id,
                email,
                displayName,
                passwordHash,
                Set.of(Role.ADMIN),
                AccountStatus.ACTIVE,
                now,
                now,
                null);
    }

    public MemberAccount verifyEmail(Instant now) {
        if (status == AccountStatus.SUSPENDED) {
            throw new IllegalStateException("A suspended account cannot be activated by email verification.");
        }
        return new MemberAccount(id, email, displayName, passwordHash, roles, AccountStatus.ACTIVE, createdAt, now, googleSubject);
    }

    public MemberAccount withPasswordHash(String replacementHash, Instant now) {
        return new MemberAccount(id, email, displayName, replacementHash, roles, status, createdAt, now, googleSubject);
    }

    public MemberAccount suspend(Instant now) {
        return new MemberAccount(id, email, displayName, passwordHash, roles, AccountStatus.SUSPENDED, createdAt, now, googleSubject);
    }

}
