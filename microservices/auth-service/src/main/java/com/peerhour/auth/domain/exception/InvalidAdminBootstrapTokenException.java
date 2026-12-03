package com.peerhour.auth.domain.exception;

public class InvalidAdminBootstrapTokenException extends RuntimeException {

    public InvalidAdminBootstrapTokenException() {
        super("The bootstrap token is invalid.");
    }
}
