package com.peerhour.auth.application.port.in;

public interface VerifyEmailUseCase {

    void verify(String email, String code);
}
