package com.peerhour.auth.domain.exception;

public class InvalidVerificationCodeException extends RuntimeException {

    public InvalidVerificationCodeException() {
        super("The verification code is invalid or expired.");
    }
}
