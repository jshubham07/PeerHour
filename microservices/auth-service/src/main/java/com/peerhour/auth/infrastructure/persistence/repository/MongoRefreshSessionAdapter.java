package com.peerhour.auth.infrastructure.persistence.repository;

import com.peerhour.auth.application.port.out.RefreshSessionPort;
import com.peerhour.auth.infrastructure.persistence.document.RefreshSessionDocument;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.Clock;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

@Component
public class MongoRefreshSessionAdapter implements RefreshSessionPort {

    private final MongoTemplate mongoTemplate;
    private final SecureRandom secureRandom;
    private final Clock clock;

    public MongoRefreshSessionAdapter(MongoTemplate mongoTemplate, SecureRandom secureRandom, Clock clock) {
        this.mongoTemplate = mongoTemplate;
        this.secureRandom = secureRandom;
        this.clock = clock;
    }

    @Override
    public String create(String accountId, Instant expiresAt) {
        String rawToken = newToken();
        Instant now = clock.instant();
        mongoTemplate.insert(new RefreshSessionDocument(
                UUID.randomUUID().toString(), digest(rawToken), accountId, UUID.randomUUID().toString(), now, expiresAt, null));
        return rawToken;
    }

    @Override
    @Transactional
    public Optional<RotatedRefreshSession> rotate(String rawToken, Instant now, Instant nextExpiry) {
        String oldHash = digest(rawToken);
        Query activeToken = Query.query(Criteria.where("tokenHash").is(oldHash)
                .and("expiresAt").gt(now)
                .and("revokedAt").is(null));
        RefreshSessionDocument previous = mongoTemplate.findAndModify(
                activeToken,
                new Update().set("revokedAt", now),
                FindAndModifyOptions.options().returnNew(false),
                RefreshSessionDocument.class);
        if (previous == null) {
            return Optional.empty();
        }

        String replacement = newToken();
        mongoTemplate.insert(new RefreshSessionDocument(
                UUID.randomUUID().toString(),
                digest(replacement),
                previous.accountId(),
                previous.familyId(),
                now,
                nextExpiry,
                null));
        return Optional.of(new RotatedRefreshSession(previous.accountId(), replacement));
    }

    @Override
    public void revoke(String rawToken, Instant now) {
        Query activeToken = Query.query(Criteria.where("tokenHash").is(digest(rawToken)).and("revokedAt").is(null));
        mongoTemplate.updateFirst(activeToken, new Update().set("revokedAt", now), RefreshSessionDocument.class);
    }

    private String newToken() {
        byte[] bytes = new byte[48];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String digest(String rawToken) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(rawToken.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("SHA-256 is unavailable.", exception);
        }
    }
}
