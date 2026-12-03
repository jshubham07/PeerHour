package com.peerhour.auth.application.usecase;

import com.peerhour.auth.application.port.in.AuthenticateMemberUseCase;
import com.peerhour.auth.application.port.out.MemberAccountRepositoryPort;
import com.peerhour.auth.application.port.out.PasswordHashPort;
import com.peerhour.auth.domain.exception.AccountNotAvailableException;
import com.peerhour.auth.domain.exception.InvalidCredentialsException;
import com.peerhour.auth.domain.enums.AccountStatus;
import com.peerhour.auth.domain.model.MemberAccount;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class AuthenticateMemberService implements AuthenticateMemberUseCase {

    private final MemberAccountRepositoryPort accounts;
    private final PasswordHashPort passwordHashes;

    public AuthenticateMemberService(MemberAccountRepositoryPort accounts, PasswordHashPort passwordHashes) {
        this.accounts = accounts;
        this.passwordHashes = passwordHashes;
    }

    @Override
    public MemberAccount authenticate(String email, String rawPassword) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        MemberAccount account = accounts.findByEmail(normalizedEmail).orElse(null);
        if (account == null) {
            passwordHashes.performDummyMatch(rawPassword);
            throw new InvalidCredentialsException();
        }
        if (!passwordHashes.matches(rawPassword, account.passwordHash())) {
            throw new InvalidCredentialsException();
        }
        if (account.status() != AccountStatus.ACTIVE) {
            throw new AccountNotAvailableException(account.status());
        }
        return account;
    }
}
