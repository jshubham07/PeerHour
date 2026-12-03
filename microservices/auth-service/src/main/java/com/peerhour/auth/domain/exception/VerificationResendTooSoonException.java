package com.peerhour.auth.domain.exception;

public class VerificationResendTooSoonException extends RuntimeException {

    public VerificationResendTooSoonException() {
        super("Wait before requesting another verification code.");
    }
}
