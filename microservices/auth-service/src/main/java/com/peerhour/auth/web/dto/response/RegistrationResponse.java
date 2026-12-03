package com.peerhour.auth.web.dto.response;

import com.peerhour.auth.domain.model.MemberAccount;

public record RegistrationResponse(String memberId, String email, String status) {

    public static RegistrationResponse from(MemberAccount account) {
        return new RegistrationResponse(account.id(), account.email(), account.status().name());
    }
}
