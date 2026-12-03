package com.peerhour.auth.application.port.out;

public interface VerificationCodePort {

    String generate();

    String hash(String accountId, String code);
}
