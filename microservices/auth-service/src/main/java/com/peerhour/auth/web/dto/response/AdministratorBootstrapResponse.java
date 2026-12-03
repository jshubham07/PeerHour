package com.peerhour.auth.web.dto.response;

import com.peerhour.auth.domain.model.MemberAccount;

import java.util.Set;

public record AdministratorBootstrapResponse(String accountId, String email, String status, Set<String> roles) {

    public static AdministratorBootstrapResponse from(MemberAccount account) {
        return new AdministratorBootstrapResponse(
                account.id(), account.email(), account.status().name(),
                account.roles().stream().map(Enum::name).collect(java.util.stream.Collectors.toUnmodifiableSet()));
    }
}
