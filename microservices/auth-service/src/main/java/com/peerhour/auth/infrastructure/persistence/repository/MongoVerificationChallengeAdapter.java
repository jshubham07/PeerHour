package com.peerhour.auth.infrastructure.persistence.repository;

import com.peerhour.auth.application.port.out.VerificationChallengePort;
import com.peerhour.auth.infrastructure.persistence.document.VerificationChallengeDocument;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Component
public class MongoVerificationChallengeAdapter implements VerificationChallengePort {

    private final MongoTemplate mongoTemplate;

    public MongoVerificationChallengeAdapter(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public Optional<Instant> mostRecentCreatedAt(String accountId, String purpose) {
        Query query = Query.query(Criteria.where("accountId").is(accountId).and("purpose").is(purpose))
                .with(Sort.by(Sort.Direction.DESC, "createdAt"));
        VerificationChallengeDocument latest = mongoTemplate.findOne(query, VerificationChallengeDocument.class);
        return latest == null ? Optional.empty() : Optional.of(latest.createdAt());
    }

    @Override
    public void replaceActive(String accountId, String purpose, String codeHash, Instant now, Instant expiresAt) {
        mongoTemplate.updateMulti(activeChallenge(accountId, purpose, now),
                new Update().set("invalidatedAt", now), VerificationChallengeDocument.class);
        mongoTemplate.insert(new VerificationChallengeDocument(
                UUID.randomUUID().toString(), accountId, purpose, codeHash, now, expiresAt, 0, null, null));
    }

    @Override
    public boolean consume(String accountId, String purpose, String codeHash, Instant now, int maximumAttempts) {
        Query query = activeChallenge(accountId, purpose, now)
                .addCriteria(Criteria.where("codeHash").is(codeHash).and("attempts").lt(maximumAttempts));
        VerificationChallengeDocument consumed = mongoTemplate.findAndModify(
                query,
                new Update().set("usedAt", now),
                FindAndModifyOptions.options().returnNew(false),
                VerificationChallengeDocument.class);
        return consumed != null;
    }

    @Override
    public void recordFailedAttempt(String accountId, String purpose, Instant now, int maximumAttempts) {
        mongoTemplate.updateFirst(
                activeChallenge(accountId, purpose, now).addCriteria(Criteria.where("attempts").lt(maximumAttempts)),
                new Update().inc("attempts", 1),
                VerificationChallengeDocument.class);
    }

    @Override
    public void invalidateActive(String accountId, String purpose, Instant now) {
        mongoTemplate.updateMulti(activeChallenge(accountId, purpose, now),
                new Update().set("invalidatedAt", now), VerificationChallengeDocument.class);
    }

    private Query activeChallenge(String accountId, String purpose, Instant now) {
        return Query.query(Criteria.where("accountId").is(accountId)
                .and("purpose").is(purpose)
                .and("expiresAt").gt(now)
                .and("usedAt").is(null)
                .and("invalidatedAt").is(null));
    }
}
