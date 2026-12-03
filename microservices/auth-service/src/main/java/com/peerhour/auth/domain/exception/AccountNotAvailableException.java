package com.peerhour.auth.domain.exception;

import com.peerhour.auth.domain.enums.AccountStatus;

public class AccountNotAvailableException extends RuntimeException {

    private final AccountStatus status;

    public AccountNotAvailableException(AccountStatus status) {
        super("This account is not available for sign-in.");
        this.status = status;
    }

    public AccountStatus status() {
        return status;
    }
}
