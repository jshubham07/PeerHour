package com.peerhour.auth.application.port.out;

import com.peerhour.auth.domain.model.MemberAccount;

import java.time.Instant;

public interface AccessTokenIssuerPort {

    IssuedAccessToken issue(MemberAccount account);

    record IssuedAccessToken(String value, Instant expiresAt) {
    }
}
