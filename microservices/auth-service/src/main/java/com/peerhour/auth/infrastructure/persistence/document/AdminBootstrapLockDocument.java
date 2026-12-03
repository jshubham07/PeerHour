package com.peerhour.auth.infrastructure.persistence.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document("admin_bootstrap_locks")
public record AdminBootstrapLockDocument(@Id String id, boolean claimed, String accountId, Instant createdAt) {
    public static final String SINGLETON_ID = "first-administrator";
}
