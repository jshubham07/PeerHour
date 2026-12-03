package com.peerhour.auth.application.port.out;

import com.peerhour.auth.domain.model.MemberAccount;

import java.util.Optional;

public interface MemberAccountRepositoryPort {

    boolean existsByEmail(String normalizedEmail);

    Optional<MemberAccount> findByEmail(String normalizedEmail);

    Optional<MemberAccount> findByGoogleSubject(String googleSubject);

    Optional<MemberAccount> findById(String id);

    MemberAccount save(MemberAccount account);
}
