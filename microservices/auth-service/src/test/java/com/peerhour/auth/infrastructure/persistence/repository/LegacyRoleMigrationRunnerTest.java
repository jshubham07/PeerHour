package com.peerhour.auth.infrastructure.persistence.repository;

import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.data.mongodb.core.MongoTemplate;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.mock;

class LegacyRoleMigrationRunnerTest {
    private final MongoTemplate mongoTemplate = mock(MongoTemplate.class);
    private final LegacyRoleMigrationTransaction migrationTransaction = mock(LegacyRoleMigrationTransaction.class);
    private final LegacyRoleMigrationRunner runner = new LegacyRoleMigrationRunner(mongoTemplate, migrationTransaction);

    @Test
    void skipsMigrationWhenAccountCollectionDoesNotExist() {
        when(mongoTemplate.collectionExists("member_accounts")).thenReturn(false);

        runner.run(new DefaultApplicationArguments());

        verify(mongoTemplate).collectionExists("member_accounts");
        verify(mongoTemplate, never()).collectionExists("refresh_sessions");
        verify(migrationTransaction, never()).migrate(true);
        verify(migrationTransaction, never()).migrate(false);
    }

    @Test
    void checksCollectionMetadataBeforeCallingTransactionalMigration() {
        when(mongoTemplate.collectionExists("member_accounts")).thenReturn(true);
        when(mongoTemplate.collectionExists("refresh_sessions")).thenReturn(true);

        runner.run(new DefaultApplicationArguments());

        verify(mongoTemplate).collectionExists("member_accounts");
        verify(mongoTemplate).collectionExists("refresh_sessions");
        verify(migrationTransaction).migrate(true);
    }
}
