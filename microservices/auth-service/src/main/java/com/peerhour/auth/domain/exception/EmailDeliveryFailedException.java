package com.peerhour.auth.domain.exception;

public class EmailDeliveryFailedException extends RuntimeException {

    public EmailDeliveryFailedException() {
        super("The verification email could not be sent. Try again later.");
    }
}
