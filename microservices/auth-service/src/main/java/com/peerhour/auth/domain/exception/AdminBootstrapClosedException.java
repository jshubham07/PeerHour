package com.peerhour.auth.domain.exception;

public class AdminBootstrapClosedException extends RuntimeException {

    public AdminBootstrapClosedException() {
        super("The first-administrator bootstrap has already been used or an administrator already exists.");
    }
}
