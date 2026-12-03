package com.peerhour.auth.domain.exception;

public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("The email address or password is incorrect.");
    }
}
