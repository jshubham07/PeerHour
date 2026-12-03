package com.peerhour.auth.domain.exception;

public class EmailDeliveryUnavailableException extends RuntimeException {

    public EmailDeliveryUnavailableException() {
        super("Email delivery is not configured. Contact the PeerHour administrator.");
    }
}
