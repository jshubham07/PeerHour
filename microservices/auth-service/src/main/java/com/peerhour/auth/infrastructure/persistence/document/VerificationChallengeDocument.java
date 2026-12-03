package com.peerhour.auth.infrastructure.persistence.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document("verification_challenges")
@CompoundIndex(name = "account_purpose_created", def = "{'accountId': 1, 'purpose': 1, 'createdAt': -1}")
public record VerificationChallengeDocument(
        @Id String id,
        String accountId,
        String purpose,
        String codeHash,
        Instant createdAt,
        Instant expiresAt,
        int attempts,
        Instant usedAt,
        Instant invalidatedAt) {
}
