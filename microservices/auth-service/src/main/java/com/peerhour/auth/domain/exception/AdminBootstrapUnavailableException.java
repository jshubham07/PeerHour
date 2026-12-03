package com.peerhour.auth.domain.exception;

public class AdminBootstrapUnavailableException extends RuntimeException {

    public AdminBootstrapUnavailableException() {
        super("First-administrator bootstrap is not configured.");
    }
}
