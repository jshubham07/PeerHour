package com.peerhour.auth.infrastructure.persistence.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.Set;

@Document("member_accounts")
public record MemberAccountDocument(
        @Id String id,
        @Indexed(unique = true) String email,
        String displayName,
        String passwordHash,
        Set<String> roles,
        String status,
        Instant createdAt,
        Instant updatedAt,
        @Indexed(name = "member_accounts_google_subject_unique", unique = true,
                partialFilter = "{ 'googleSubject': { '$type': 'string' } }") String googleSubject) {
}
