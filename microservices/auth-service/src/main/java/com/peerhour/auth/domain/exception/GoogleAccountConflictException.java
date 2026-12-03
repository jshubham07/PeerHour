package com.peerhour.auth.domain.exception;

public class GoogleAccountConflictException extends RuntimeException {
    public GoogleAccountConflictException() {
        super("This Google identity cannot be used with an existing PeerHour account.");
    }
}
