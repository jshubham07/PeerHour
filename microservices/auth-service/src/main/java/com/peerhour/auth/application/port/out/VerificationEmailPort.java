package com.peerhour.auth.application.port.out;

import java.time.Duration;

public interface VerificationEmailPort {

    boolean isConfigured();

    void sendVerificationCode(String email, String displayName, String code, Duration lifetime);
}
