package com.peerhour.auth.application.port.in;

public interface ResendEmailVerificationUseCase {

    void resend(String email);
}
