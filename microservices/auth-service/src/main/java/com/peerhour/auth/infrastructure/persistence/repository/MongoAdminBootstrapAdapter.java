package com.peerhour.auth.infrastructure.persistence.repository;

import com.peerhour.auth.application.port.out.AdminBootstrapPort;
import com.peerhour.auth.application.port.out.MemberAccountRepositoryPort;
import com.peerhour.auth.domain.enums.Role;
import com.peerhour.auth.domain.model.MemberAccount;
import com.peerhour.auth.infrastructure.persistence.document.AdminBootstrapLockDocument;
import com.peerhour.auth.infrastructure.persistence.document.MemberAccountDocument;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class MongoAdminBootstrapAdapter implements AdminBootstrapPort {

    private final MongoTemplate mongoTemplate;
    private final MemberAccountRepositoryPort accounts;

    public MongoAdminBootstrapAdapter(MongoTemplate mongoTemplate, MemberAccountRepositoryPort accounts) {
        this.mongoTemplate = mongoTemplate;
        this.accounts = accounts;
    }

    @Override
    @Transactional
    public boolean createFirstAdministrator(MemberAccount administrator) {
        AdminBootstrapLockDocument claim = mongoTemplate.findAndModify(
                Query.query(Criteria.where("_id").is(AdminBootstrapLockDocument.SINGLETON_ID)
                        .and("claimed").is(false)),
                new Update()
                        .set("claimed", true)
                        .set("accountId", administrator.id()),
                FindAndModifyOptions.options().returnNew(true),
                AdminBootstrapLockDocument.class);
        if (claim == null) {
            return false;
        }

        boolean administratorExists = mongoTemplate.exists(
                Query.query(Criteria.where("roles").is(Role.ADMIN.name())),
                MemberAccountDocument.class);
        if (administratorExists) {
            return false;
        }
        accounts.save(administrator);
        return true;
    }

    @EventListener(ApplicationReadyEvent.class)
    void ensureBootstrapLockExists() {
        try {
            mongoTemplate.insert(new AdminBootstrapLockDocument(
                    AdminBootstrapLockDocument.SINGLETON_ID, false, null, java.time.Instant.EPOCH));
        } catch (org.springframework.dao.DuplicateKeyException alreadyInitialized) {
            // Each Auth instance races safely to initialize the same singleton guard.
        }
    }
}
