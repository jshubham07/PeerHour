package com.peerhour.auth.application.port.in;

public interface StartEmailVerificationUseCase {

    void start(String accountId, String email, String displayName);
}
