package com.peerhour.auth.application.port.out;

public interface PasswordHashPort {

    String hash(String rawPassword);

    boolean matches(String rawPassword, String passwordHash);

    void performDummyMatch(String rawPassword);
}
