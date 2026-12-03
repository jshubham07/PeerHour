package com.peerhour.auth.infrastructure.persistence.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document("refresh_sessions")
public record RefreshSessionDocument(
        @Id String id,
        @Indexed(unique = true) String tokenHash,
        String accountId,
        String familyId,
        Instant createdAt,
        Instant expiresAt,
        Instant revokedAt) {
}
