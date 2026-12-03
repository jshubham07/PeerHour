package com.peerhour.auth.infrastructure.persistence.mapper;

import com.peerhour.auth.domain.enums.AccountStatus;
import com.peerhour.auth.domain.enums.Role;
import com.peerhour.auth.domain.model.MemberAccount;
import com.peerhour.auth.infrastructure.persistence.document.MemberAccountDocument;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class MemberAccountPersistenceMapper {

    public MemberAccountDocument toDocument(MemberAccount account) {
        return new MemberAccountDocument(
                account.id(),
                account.email(),
                account.displayName(),
                account.passwordHash(),
                account.roles().stream().map(Enum::name).collect(Collectors.toUnmodifiableSet()),
                account.status().name(),
                account.createdAt(),
                account.updatedAt(),
                account.googleSubject());
    }

    public MemberAccount toDomain(MemberAccountDocument document) {
        Set<Role> roles = document.roles().stream().map(Role::valueOf).collect(Collectors.toUnmodifiableSet());
        return new MemberAccount(
                document.id(),
                document.email(),
                document.displayName(),
                document.passwordHash(),
                roles,
                AccountStatus.valueOf(document.status()),
                document.createdAt(),
                document.updatedAt(),
                document.googleSubject());
    }
}
