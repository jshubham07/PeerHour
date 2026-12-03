package com.peerhour.auth.infrastructure.persistence.repository;

import com.peerhour.auth.application.port.out.MemberAccountRepositoryPort;
import com.peerhour.auth.domain.exception.EmailAlreadyRegisteredException;
import com.peerhour.auth.domain.model.MemberAccount;
import com.peerhour.auth.infrastructure.persistence.mapper.MemberAccountPersistenceMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class MongoMemberAccountAdapter implements MemberAccountRepositoryPort {

    private final MemberAccountSpringDataRepository repository;
    private final MemberAccountPersistenceMapper mapper;

    public MongoMemberAccountAdapter(
            MemberAccountSpringDataRepository repository,
            MemberAccountPersistenceMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public boolean existsByEmail(String normalizedEmail) {
        return repository.existsByEmail(normalizedEmail);
    }

    @Override
    public Optional<MemberAccount> findByEmail(String normalizedEmail) {
        return repository.findByEmail(normalizedEmail).map(mapper::toDomain);
    }

    @Override
    public Optional<MemberAccount> findByGoogleSubject(String googleSubject) {
        return repository.findByGoogleSubject(googleSubject).map(mapper::toDomain);
    }

    @Override
    public Optional<MemberAccount> findById(String id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    @Override
    public MemberAccount save(MemberAccount account) {
        try {
            return mapper.toDomain(repository.save(mapper.toDocument(account)));
        } catch (DuplicateKeyException duplicate) {
            throw new EmailAlreadyRegisteredException();
        }
    }
}
