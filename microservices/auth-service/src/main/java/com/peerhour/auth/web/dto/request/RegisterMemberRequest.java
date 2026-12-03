package com.peerhour.auth.web.dto.request;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterMemberRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(min = 2, max = 60) String displayName,
        @NotBlank @Size(min = 12, max = 128) String password,
        @AssertTrue(message = "You must accept the terms of service to create an account.") boolean termsAccepted) {
}
