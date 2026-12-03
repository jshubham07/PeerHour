package com.peerhour.auth.application.port.out;

public interface AdminBootstrapCredentialPort {

    boolean isConfigured();

    boolean matches(String suppliedToken);
}
