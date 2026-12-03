package com.peerhour.auth.application.dto;

import java.util.Locale;
import java.util.Objects;

public record GoogleIdentity(String subject, String email, String displayName) {
    public GoogleIdentity {
        subject = Objects.requireNonNull(subject, "subject is required").trim();
        email = Objects.requireNonNull(email, "email is required").trim().toLowerCase(Locale.ROOT);
        displayName = Objects.requireNonNull(displayName, "displayName is required").trim();
        if (subject.isEmpty() || email.isEmpty() || displayName.isEmpty()) {
            throw new IllegalArgumentException("Google identity fields must not be blank.");
        }
    }
}
