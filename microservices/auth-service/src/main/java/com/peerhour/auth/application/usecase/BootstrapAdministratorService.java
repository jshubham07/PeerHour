package com.peerhour.auth.application.usecase;

import com.peerhour.auth.application.port.in.BootstrapAdministratorUseCase;
import com.peerhour.auth.application.port.out.AdminBootstrapCredentialPort;
import com.peerhour.auth.application.port.out.AdminBootstrapPort;
import com.peerhour.auth.application.port.out.PasswordHashPort;
import com.peerhour.auth.domain.exception.AdminBootstrapClosedException;
import com.peerhour.auth.domain.exception.AdminBootstrapUnavailableException;
import com.peerhour.auth.domain.exception.InvalidAdminBootstrapTokenException;
import com.peerhour.auth.domain.model.MemberAccount;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.Locale;
import java.util.UUID;

@Service
public class BootstrapAdministratorService implements BootstrapAdministratorUseCase {

    private final AdminBootstrapCredentialPort credentials;
    private final AdminBootstrapPort bootstrap;
    private final PasswordHashPort passwordHashes;
    private final Clock clock;

    public BootstrapAdministratorService(
            AdminBootstrapCredentialPort credentials,
            AdminBootstrapPort bootstrap,
            PasswordHashPort passwordHashes,
            Clock clock) {
        this.credentials = credentials;
        this.bootstrap = bootstrap;
        this.passwordHashes = passwordHashes;
        this.clock = clock;
    }

    @Override
    public MemberAccount bootstrap(String suppliedToken, String email, String displayName, String rawPassword) {
        if (!credentials.isConfigured()) {
            throw new AdminBootstrapUnavailableException();
        }
        if (!credentials.matches(suppliedToken)) {
            throw new InvalidAdminBootstrapTokenException();
        }
        var now = clock.instant();
        MemberAccount administrator = MemberAccount.activeAdministrator(
                UUID.randomUUID().toString(),
                email.trim().toLowerCase(Locale.ROOT),
                displayName,
                passwordHashes.hash(rawPassword),
                now);
        if (!bootstrap.createFirstAdministrator(administrator)) {
            throw new AdminBootstrapClosedException();
        }
        return administrator;
    }
}
