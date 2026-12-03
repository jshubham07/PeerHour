package com.peerhour.auth.web.dto.response;

import com.peerhour.auth.application.dto.AuthenticationResult;

import java.time.Instant;
import java.util.List;

public record AuthenticationResponse(
        Instant expiresAt,
        AuthenticatedMember member) {

    public static AuthenticationResponse from(AuthenticationResult result) {
        return new AuthenticationResponse(
                result.accessTokenExpiresAt(),
                new AuthenticatedMember(
                        result.account().id(),
                        result.account().email(),
                        result.account().displayName(),
                        result.account().roles().stream().map(Enum::name).sorted().toList()));
    }

    public record AuthenticatedMember(String id, String email, String displayName, List<String> roles) {
    }
}
