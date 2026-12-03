package com.peerhour.auth.infrastructure.persistence.repository;

import com.peerhour.auth.infrastructure.persistence.document.MemberAccountDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface MemberAccountSpringDataRepository extends MongoRepository<MemberAccountDocument, String> {

    boolean existsByEmail(String email);

    Optional<MemberAccountDocument> findByEmail(String email);

    Optional<MemberAccountDocument> findByGoogleSubject(String googleSubject);
}
