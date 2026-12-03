package com.peerhour.auth.infrastructure.persistence.repository;

import com.peerhour.auth.application.service.RoleMigrationPolicy;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Component
public class LegacyRoleMigrationTransaction {

    private static final Logger LOGGER = LoggerFactory.getLogger(LegacyRoleMigrationTransaction.class);
    private static final String ACCOUNT_COLLECTION = "member_accounts";
    private static final List<String> LEGACY_ROLES = List.of(
            "MEMBER", "ROLE_MEMBER", "COMMUNITY_MODERATOR", "ROLE_COMMUNITY_MODERATOR");

    private final MongoTemplate mongoTemplate;
    private final RoleMigrationPolicy policy;
    private final Clock clock;

    public LegacyRoleMigrationTransaction(MongoTemplate mongoTemplate, RoleMigrationPolicy policy, Clock clock) {
        this.mongoTemplate = mongoTemplate;
        this.policy = policy;
        this.clock = clock;
    }

    @Transactional
    public void migrate(boolean refreshSessionCollectionExists) {
        MongoCollection<Document> accounts = mongoTemplate.getCollection(ACCOUNT_COLLECTION);
        List<Document> legacyAccounts = accounts.find(Filters.or(
                        Filters.in("roles", LEGACY_ROLES),
                        Filters.in("role", LEGACY_ROLES)))
                .into(new ArrayList<>());
        if (legacyAccounts.isEmpty()) {
            LOGGER.info("Role migration found no legacy-role accounts; no account migration was needed.");
            return;
        }

        List<Object> moderatorAccountIds = new ArrayList<>();
        int migratedCount = 0;
        for (Document account : legacyAccounts) {
            RoleMigrationPolicy.MigrationResult migration = policy.migrate(readRoles(account));
            if (!migration.changed()) {
                continue;
            }
            if (migration.wasModerator()) {
                moderatorAccountIds.add(account.get("_id"));
            }
            accounts.updateOne(
                    Filters.eq("_id", account.get("_id")),
                    new Document("$set", new Document("roles", migration.roles())
                            .append("roleMigratedAt", clock.instant()))
                            .append("$unset", new Document("role", "")));
            migratedCount++;
        }

        long revokedSessions = revokeModeratorSessions(moderatorAccountIds, refreshSessionCollectionExists);
        mongoTemplate.getCollection("security_audit").insertOne(new Document("_id", UUID.randomUUID().toString())
                .append("eventType", "LEGACY_ROLE_MIGRATION")
                .append("migratedAccountCount", migratedCount)
                .append("revokedRefreshSessionCount", revokedSessions)
                .append("createdAt", clock.instant()));
        LOGGER.info("Role migration completed for {} accounts; {} legacy refresh sessions were revoked.",
                migratedCount, revokedSessions);
    }

    private long revokeModeratorSessions(List<Object> moderatorAccountIds, boolean refreshSessionCollectionExists) {
        if (moderatorAccountIds.isEmpty() || !refreshSessionCollectionExists) {
            return 0;
        }
        return mongoTemplate.getCollection("refresh_sessions")
                .updateMany(Filters.and(
                                Filters.in("accountId", moderatorAccountIds),
                                Filters.or(Filters.exists("revokedAt", false), Filters.eq("revokedAt", null))),
                        new Document("$set", new Document("revokedAt", clock.instant())))
                .getModifiedCount();
    }

    private List<String> readRoles(Document account) {
        List<String> roles = new ArrayList<>();
        Object storedRoles = account.get("roles");
        if (storedRoles instanceof Collection<?> collection) {
            collection.stream().filter(String.class::isInstance).map(String.class::cast).forEach(roles::add);
        } else if (storedRoles instanceof String role) {
            roles.add(role);
        }
        Object singularRole = account.get("role");
        if (singularRole instanceof String role) {
            roles.add(role);
        }
        return roles;
    }
}
