package com.peerhour.auth.application.dto;

import com.peerhour.auth.domain.model.MemberAccount;

import java.time.Instant;

public record AuthenticationResult(
        MemberAccount account,
        String accessToken,
        Instant accessTokenExpiresAt,
        String refreshToken) {
}
