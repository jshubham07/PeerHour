package com.peerhour.auth.infrastructure.persistence.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;

@Component
public class LegacyRoleMigrationRunner implements ApplicationRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(LegacyRoleMigrationRunner.class);
    private static final String ACCOUNT_COLLECTION = "member_accounts";
    private static final String REFRESH_SESSION_COLLECTION = "refresh_sessions";

    private final MongoTemplate mongoTemplate;
    private final LegacyRoleMigrationTransaction migrationTransaction;

    public LegacyRoleMigrationRunner(
            MongoTemplate mongoTemplate,
            LegacyRoleMigrationTransaction migrationTransaction) {
        this.mongoTemplate = mongoTemplate;
        this.migrationTransaction = migrationTransaction;
    }

    @Override
    public void run(ApplicationArguments arguments) {
        if (!mongoTemplate.collectionExists(ACCOUNT_COLLECTION)) {
            LOGGER.info("Role migration found no account collection; no account migration was needed.");
            return;
        }

        boolean refreshSessionCollectionExists = mongoTemplate.collectionExists(REFRESH_SESSION_COLLECTION);
        migrationTransaction.migrate(refreshSessionCollectionExists);
    }
}
